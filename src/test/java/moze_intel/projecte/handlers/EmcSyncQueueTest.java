package moze_intel.projecte.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

class EmcSyncQueueTest {

    private static final int INTERVAL = 10;

    /** Stands in for the server: who has the table open, and what was sent when. */
    private static final class Server implements EmcSyncQueue.Target {

        final Set<String> tableOpen = new HashSet<>();
        final List<String> sent = new ArrayList<>();
        final List<Integer> sentAt = new ArrayList<>();
        int now;

        @Override
        public boolean sendToOpenTable(String player, double emc) {
            if (!tableOpen.contains(player)) {
                return false;
            }
            sent.add(player + "=" + emc);
            sentAt.add(now);
            return true;
        }

        void run(EmcSyncQueue queue, int ticks) {
            for (int i = 0; i < ticks; i++) {
                now++;
                queue.tick(this);
            }
        }
    }

    @Test
    void sendsTheLatestValueAfterTheInterval() {
        EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
        Server server = new Server();
        server.tableOpen.add("a");

        queue.request("a", 1);
        server.run(queue, 5);
        queue.request("a", 2);
        queue.request("a", 3);
        server.run(queue, 4);
        assertTrue(server.sent.isEmpty());

        server.run(queue, 1);
        assertEquals(Arrays.asList("a=3.0"), server.sent);
    }

    @Test
    void repeatsTheValueWhileTheTableIsOpen() {
        EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
        Server server = new Server();
        server.tableOpen.add("a");

        queue.request("a", 1);
        server.run(queue, 35);

        assertEquals(Arrays.asList("a=1.0", "a=1.0", "a=1.0"), server.sent);
        assertEquals(Arrays.asList(10, 20, 30), server.sentAt);
        assertEquals(1, queue.pendingCount());
    }

    @Test
    void aNewValueWaitsForTheNextSend() {
        EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
        Server server = new Server();
        server.tableOpen.add("a");

        queue.request("a", 1);
        server.run(queue, 13);
        queue.request("a", 2);
        server.run(queue, 6);
        assertEquals(Arrays.asList("a=1.0"), server.sent);

        server.run(queue, 1);
        assertEquals(Arrays.asList("a=1.0", "a=2.0"), server.sent);
    }

    @Test
    void forgetsThePlayerWhenTheTableIsClosed() {
        EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
        Server server = new Server();
        server.tableOpen.add("a");

        queue.request("a", 1);
        server.run(queue, INTERVAL);
        server.tableOpen.remove("a");
        server.run(queue, INTERVAL);
        assertEquals(0, queue.pendingCount());

        // Opening the table again sends nothing until something is requested.
        server.tableOpen.add("a");
        server.run(queue, 50);
        assertEquals(Arrays.asList("a=1.0"), server.sent);

        queue.request("a", 2);
        server.run(queue, INTERVAL);
        assertEquals(Arrays.asList("a=1.0", "a=2.0"), server.sent);
    }

    @Test
    void sendsNothingWithoutAnOpenTable() {
        EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
        Server server = new Server();

        queue.request("a", 1);
        server.run(queue, 50);

        assertTrue(server.sent.isEmpty());
        assertEquals(0, queue.pendingCount());
    }

    @Test
    void removedPlayerGetsNothing() {
        EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
        Server server = new Server();
        server.tableOpen.add("a");

        queue.request("a", 1);
        queue.remove("a");
        server.run(queue, 50);

        assertTrue(server.sent.isEmpty());
    }

    @Test
    void playersDoNotDelayEachOther() {
        EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
        Server server = new Server();
        server.tableOpen.add("a");
        server.tableOpen.add("b");

        queue.request("a", 1);
        server.run(queue, 3);
        queue.request("b", 2);
        server.run(queue, 7);
        assertEquals(Arrays.asList("a=1.0"), server.sent);
        server.run(queue, 3);
        assertEquals(Arrays.asList("a=1.0", "b=2.0"), server.sent);
    }

    @Test
    void neverSendsFasterThanTheIntervalAndAlwaysDeliversTheLastValue() {
        Random rand = new Random(7L);
        for (int round = 0; round < 200; round++) {
            EmcSyncQueue queue = new EmcSyncQueue(INTERVAL);
            Server server = new Server();
            server.tableOpen.add("a");

            double last = -1;
            for (int tick = 0; tick < 300; tick++) {
                if (rand.nextInt(4) == 0) {
                    last = rand.nextInt(5);
                    queue.request("a", last);
                }
                server.run(queue, 1);
            }
            server.run(queue, INTERVAL);

            for (int i = 1; i < server.sentAt.size(); i++) {
                assertEquals(INTERVAL, server.sentAt.get(i) - server.sentAt.get(i - 1));
            }
            if (last >= 0) {
                assertEquals("a=" + last, server.sent.get(server.sent.size() - 1));
            }
        }
    }
}
