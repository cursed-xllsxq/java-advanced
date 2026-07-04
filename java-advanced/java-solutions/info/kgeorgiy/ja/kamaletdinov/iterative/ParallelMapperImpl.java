package info.kgeorgiy.ja.kamaletdinov.iterative;

import info.kgeorgiy.java.advanced.mapper.ParallelMapper;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

public class ParallelMapperImpl implements ParallelMapper {

    private final Thread[] workers;
    private final TasksQueue tasksQueue = new TasksQueue();
    @Override
    public <T, R> List<R> map(Function<? super T, ? extends R> function, List<? extends T> list) throws InterruptedException {
        List<Task<R>> currentTasks = new ArrayList<>(list.size());
        for (T el : list) {
            currentTasks.add(new Task<>(() -> function.apply(el)));
        }
        tasksQueue.add(currentTasks);
        List<R> result = new ArrayList<>(Collections.nCopies(list.size(), null));
        List<RuntimeException> exceptions = new ArrayList<>();

        for (int i = 0; i < result.size(); i++) {
            RuntimeException exception = currentTasks.get(i).getError();
            if (exception != null) exceptions.add(exception);
            else result.set(i, currentTasks.get(i).getResult());



        }
        if (!exceptions.isEmpty()) {
            Iterator<RuntimeException> iterator = exceptions.iterator();
            RuntimeException exception = iterator.next();
            while (iterator.hasNext()) {
                exception.addSuppressed(iterator.next());
            }
            throw exception;
        }

        return result;


    }

    public ParallelMapperImpl(int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("threads should be > 1");
        }
        this.workers = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            // :NOTE:
//            workers[i] = Thread.ofPlatform().start(() -> {
//                try {
//                    // :NOTE: Thread.currentThread().isInterrupted()
//                    while (true) {
//                        Task<?> task = tasksQueue.get();
//                        task.run();
//                    }
//                } catch (InterruptedException ignored) {
//                    Thread.currentThread().interrupt();
//                } catch (RuntimeException ignored) {
//
//                }
//            });
            workers[i] = new Thread(() -> {
                try {
                    // :NOTE: Thread.currentThread().isInterrupted()
                    while (true) {
                        Task<?> task = tasksQueue.get();
                        task.run();
                    }
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException ignored) {

                }
            });
            workers[i].start();
        }
    }


    @Override
    public void close() {
        tasksQueue.close();
        for (Thread worker : workers) {
            worker.interrupt();
        }

        for (Thread worker : workers) {
            try {
                worker.join(); // :NOTE: не дожидаемся, нужен while или i--
            } catch (InterruptedException ignored) {
                worker.interrupt();
            }
        }
    }


    // :NOTE: style
        private static class TasksQueue {
        boolean closed = false;
        private final Queue<Task<?>> tasks = new ArrayDeque<>();
        private synchronized <H> void  add(Collection<Task<H>> newTasks) { // :NOTE: naming
            if (closed) {
                throw new IllegalStateException("queue closed");
            }
            tasks.addAll(newTasks);
            notifyAll();
        }

        private synchronized void close() {
            closed = true;
            notifyAll();
        }
        private synchronized Task<?> get() throws InterruptedException {
            while (tasks.isEmpty() && !closed) {
                wait();
            }
            if (closed) throw new IllegalStateException("queue closed");
            return tasks.poll();
        }
    }
    private static class Task<R> {
        private final Supplier<R> job;
        private boolean done = false;
        private RuntimeException exception;
        private R result = null;

        Task(Supplier<R> job) {
            this.job = job;
        }

        private void run() {
            R res = null;
            RuntimeException e1 = null;
            try {
                res = job.get();
            } catch (RuntimeException e) {
                e1 = e;
            }
            if (Thread.currentThread().isInterrupted()) {
                e1 = new IllegalStateException("mapper closed");
            }
            synchronized (this) {
                result = res;
                exception = e1;
                done = true;
                notifyAll();
            }
        }

        private synchronized R getResult() throws InterruptedException {
            while (!done) {
                wait();
            }
            if (exception != null) {
                throw exception;
            }
            return result;
        }

        // :NOTE: naming
        private synchronized RuntimeException getError() throws InterruptedException {
            while (!done) {
                wait();
            }
            return exception;
        }

    }
}
