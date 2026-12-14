package fr.maxlego08.menu.dialog.canvas.pack;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenerationQueueTest {

    @Test
    void aRequestRunsOnTheExecutorNotOnTheCaller() {
        Queue<Runnable> tasks = new ArrayDeque<>();
        List<String> generated = new ArrayList<>();
        GenerationQueue queue = new GenerationQueue(tasks::add, generated::add, () -> true);

        queue.request("dialogs loaded");

        assertEquals(List.of(), generated);
        assertEquals(1, tasks.size());
        tasks.poll().run();
        assertEquals(List.of("dialogs loaded"), generated);
    }

    @Test
    void requestsDuringAGenerationAreMergedIntoOneMoreWithTheLastReason() {
        Queue<Runnable> tasks = new ArrayDeque<>();
        List<String> generated = new ArrayList<>();
        GenerationQueue[] queue = new GenerationQueue[1];
        queue[0] = new GenerationQueue(tasks::add, reason -> {
            generated.add(reason);
            if (generated.size() == 1) {
                queue[0].request("during 1");
                queue[0].request("during 2");
            }
        }, () -> true);

        queue[0].request("before 1");
        queue[0].request("before 2");
        assertEquals(1, tasks.size());
        tasks.poll().run();

        assertEquals(List.of("before 2", "during 2"), generated);
        assertTrue(tasks.isEmpty());
    }

    @Test
    void nothingRunsOnceThePluginIsDisabled() {
        Queue<Runnable> tasks = new ArrayDeque<>();
        List<String> generated = new ArrayList<>();
        AtomicBoolean enabled = new AtomicBoolean(true);
        GenerationQueue queue = new GenerationQueue(tasks::add, generated::add, enabled::get);

        queue.request("reload");
        enabled.set(false);
        tasks.poll().run();

        assertEquals(List.of(), generated);
        queue.request("again");
        tasks.poll().run();
        assertEquals(List.of(), generated);
    }

    @Test
    void aFailedGenerationDoesNotBlockTheNextRequest() {
        Queue<Runnable> tasks = new ArrayDeque<>();
        AtomicInteger calls = new AtomicInteger();
        GenerationQueue queue = new GenerationQueue(tasks::add, reason -> {
            if (calls.incrementAndGet() == 1) throw new IllegalStateException("broken");
        }, () -> true);

        queue.request("first");
        try {
            tasks.poll().run();
        } catch (IllegalStateException expected) {
        }
        queue.request("second");
        tasks.poll().run();

        assertEquals(2, calls.get());
    }

    @Test
    void generationsNeverOverlapAndTheLastRequestIsAlwaysGenerated() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            AtomicInteger running = new AtomicInteger();
            AtomicInteger overlaps = new AtomicInteger();
            List<String> generated = Collections.synchronizedList(new ArrayList<>());
            GenerationQueue queue = new GenerationQueue(executor, reason -> {
                if (running.incrementAndGet() > 1) overlaps.incrementAndGet();
                generated.add(reason);
                Thread.onSpinWait();
                running.decrementAndGet();
            }, () -> true);

            int threads = 8;
            CountDownLatch done = new CountDownLatch(threads);
            for (int thread = 0; thread < threads; thread++) {
                int id = thread;
                new Thread(() -> {
                    for (int index = 0; index < 500; index++) queue.request(id + ":" + index);
                    done.countDown();
                }).start();
            }
            assertTrue(done.await(10, TimeUnit.SECONDS));
            queue.request("last");

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (!generated.contains("last") && System.nanoTime() < deadline) Thread.onSpinWait();
            assertTrue(generated.contains("last"));
            assertEquals(0, overlaps.get());
        } finally {
            executor.shutdownNow();
        }
    }
}
