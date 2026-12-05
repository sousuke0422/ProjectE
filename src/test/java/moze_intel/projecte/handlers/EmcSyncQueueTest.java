package moze_intel.projecte.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;

class EmcSyncQueueTest {

    private static final int DELAY = 10;

    /** Stands in for the server: who has which table open, and what was sent when. */
    private static final class Server implements EmcSyncQueue.Target {

        final Map<String, Object> openTables = new HashMap<>();
        final List<String> sent = new ArrayList<>();
        final List<Integer> sentAt = new ArrayList<>();
        int now;

        @Override
        public Object getOpenTable(String player) {
            return openTables.get(player);
        }

        @Override
        public void send(String player, double emc) {
            sent.add(player + "=" + emc);
            sentAt.add(now);
        }

        void run(EmcSyncQueue queue, int ticks) {
            for (int i = 0; i < ticks; i++) {
                now++;
                queue.tick(this);
            }
        }
    }

    private static List<String> list(String... values) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            result.add(value);
        }
        return result;
    }

    @Test
    void sendsTheLatestValueAfterTheDelay() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        server.run(queue, 5);
        queue.request("a", table, 2);
        queue.request("a", table, 3);
        server.run(queue, 4);
        assertTrue(server.sent.isEmpty());

        server.run(queue, 1);
        assertEquals(list("a=3.0"), server.sent);
    }

    @Test
    void sendsNothingMoreWhileNothingIsRequested() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        server.run(queue, 200);

        assertEquals(list("a=1.0"), server.sent);
        assertEquals(0, queue.pendingCount());
    }

    @Test
    void ignoresTheValueTheTableAlreadyHas() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        server.run(queue, DELAY);
        queue.request("a", table, 1);
        queue.request("a", table, 1);
        server.run(queue, 50);

        assertEquals(list("a=1.0"), server.sent);
        assertEquals(0, queue.pendingCount());
    }

    @Test
    void sendsAValueThatChangedAndCameBack() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        server.run(queue, DELAY);
        queue.request("a", table, 2);
        queue.request("a", table, 1);
        server.run(queue, DELAY);

        assertEquals(list("a=1.0", "a=1.0"), server.sent);
    }

    @Test
    void sendsTheSameValueToANewlyOpenedTable() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        server.run(queue, DELAY);

        Object reopened = new Object();
        server.openTables.put("a", reopened);
        queue.request("a", reopened, 1);
        server.run(queue, DELAY);

        assertEquals(list("a=1.0", "a=1.0"), server.sent);
    }

    @Test
    void resyncSendsTheSameValueAgain() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        server.run(queue, DELAY);
        queue.requestResync("a", 1);
        server.run(queue, DELAY);

        assertEquals(list("a=1.0", "a=1.0"), server.sent);
    }

    @Test
    void dropsTheRequestWhenTheTableIsClosed() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        server.openTables.remove("a");
        server.run(queue, 50);

        assertTrue(server.sent.isEmpty());
        assertEquals(0, queue.pendingCount());
    }

    @Test
    void removedPlayerGetsNothing() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object table = new Object();
        server.openTables.put("a", table);

        queue.request("a", table, 1);
        queue.remove("a");
        server.run(queue, 50);

        assertTrue(server.sent.isEmpty());
    }

    @Test
    void playersDoNotDelayEachOther() {
        EmcSyncQueue queue = new EmcSyncQueue(DELAY);
        Server server = new Server();
        Object tableA = new Object();
        Object tableB = new Object();
        server.openTables.put("a", tableA);
        server.openTables.put("b", tableB);

        queue.request("a", tableA, 1);
        server.run(queue, 3);
        queue.request("b", tableB, 2);
        server.run(queue, 7);
        assertEquals(list("a=1.0"), server.sent);
        server.run(queue, 3);
        assertEquals(list("a=1.0", "b=2.0"), server.sent);
    }

    @Test
    void neverSendsFasterThanTheDelayAndAlwaysDeliversTheLastValue() {
        Random rand = new Random(7L);
        for (int round = 0; round < 200; round++) {
            EmcSyncQueue queue = new EmcSyncQueue(DELAY);
            Server server = new Server();
            Object table = new Object();
            server.openTables.put("a", table);

            double last = -1;
            for (int tick = 0; tick < 300; tick++) {
                if (rand.nextInt(4) == 0) {
                    last = rand.nextInt(5);
                    queue.request("a", table, last);
                }
                server.run(queue, 1);
            }
            server.run(queue, DELAY);

            for (int i = 1; i < server.sentAt.size(); i++) {
                assertTrue(server.sentAt.get(i) - server.sentAt.get(i - 1) >= DELAY, "sent too fast");
            }
            if (last >= 0) {
                assertEquals("a=" + last, server.sent.get(server.sent.size() - 1));
            }
            assertEquals(0, queue.pendingCount());
        }
    }
}
