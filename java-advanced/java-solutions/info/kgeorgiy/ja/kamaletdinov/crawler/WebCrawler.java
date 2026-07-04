package info.kgeorgiy.ja.kamaletdinov.crawler;

import info.kgeorgiy.java.advanced.crawler.*;

import java.io.IOException;
import java.net.MalformedURLException;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Predicate;

public class WebCrawler implements AdvancedCrawler {

    private final Downloader downloader;
    private final ExecutorService downloadersPool;
    private final ExecutorService extractorsPool;
    private final int perHost;
    private final ConcurrentHashMap<String, HostQueue> hosts = new ConcurrentHashMap<>(); // :NOTE: не очищается

    /**
     * Creates a new {@code WebCrawler} instance.
     *
     * @param downloader  component used to download pages and extract links
     * @param downloaders maximum number of concurrent download tasks
     * @param extractors  maximum number of concurrent extraction tasks
     * @param perHost     maximum number of concurrent downloads per host
     */
    public WebCrawler(Downloader downloader, int downloaders, int extractors, int perHost) {
        this.downloader = downloader;
        this.downloadersPool = Executors.newFixedThreadPool(downloaders);
        this.extractorsPool = Executors.newFixedThreadPool(extractors);
        this.perHost = perHost;
    }

    private class HostQueue {
        private int active = 0;
        private final Queue<Runnable> queue = new ArrayDeque<>();

        synchronized void add(Runnable task) {
            if (active < perHost) {
                active++;
                downloadersPool.submit(task);
            } else {
                queue.add(task);
            }

        }

        synchronized void done() {
            if (!queue.isEmpty()) {
                downloadersPool.submit(queue.poll());
            } else {
                active--;
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Result advancedDownload(String url, int depth, List<String> hosts) {
        Set<String> setHosts = new HashSet<>();
        setHosts.addAll(hosts);
        return downloadImpl(url, depth,
                u -> {
                    try {
                        return setHosts.contains(URLUtils.getHost(u));
                    } catch (MalformedURLException e) {
                        return false;
                    }
                }
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Result download(String url, int depth, List<String> includes) {
        Set<String> includeSet = new HashSet<>();
        includeSet.addAll(includes);
        Map<String, Boolean> cache = new ConcurrentHashMap<>();

        Predicate<String> filter = u -> cache.computeIfAbsent(u, key ->
                includeSet.stream().anyMatch(key::contains));

        return downloadImpl(url, depth, filter);
    }

    private Result downloadImpl(String url, int depth, Predicate<String> filter) {

        Set<String> visited = ConcurrentHashMap.newKeySet();
        Queue<String> downloaded = new ConcurrentLinkedQueue<>();
        Map<String, IOException> errors = new ConcurrentHashMap<>();

        Queue<String> currentLevel = new ConcurrentLinkedQueue<>();
        if (filter.test(url)) {
            currentLevel.add(url);
        }

        for (int d = 1; d <= depth; d++) {

            Queue<String> nextLevel = new ConcurrentLinkedQueue<>();
            Phaser phaser = new Phaser(1);

            for (String u : currentLevel) {

                if (!filter.test(u)) {
                    continue;
                }

                if (!visited.add(u)) {
                    continue;
                }


                int finalD = d;
                String host;
                try {
                    host = URLUtils.getHost(u);
                } catch (MalformedURLException e) {
                    errors.put(u, e);
                    continue;
                }

                HostQueue hostQueue = hosts.computeIfAbsent(host, _ -> new HostQueue());
                phaser.register();
                downloadersPool.submit(() -> {
                                                // :NOTE: зачем делать задачу, которая кладет задачу?
                    hostQueue.add(() -> {
                        try {
                            Document doc = downloader.download(u);
                            downloaded.add(u);

                            if (finalD < depth) {

                                phaser.register();

                                extractorsPool.submit(() -> {
                                    try {
                                        List<String> links = doc.extractLinks();

                                        for (String link : links) {
                                            if (filter.test(link)) {
                                                nextLevel.add(link);
                                            }
                                        }

                                    } catch (IOException e) {
                                        errors.put(u, e);
                                    } finally {
                                        phaser.arriveAndDeregister();
                                    }
                                });

                            }

                        } catch (IOException e) {
                            errors.put(u, e);
                        } finally {
                            hostQueue.done();
                            phaser.arriveAndDeregister();
                        }
                    });
                });
            }

            phaser.arriveAndAwaitAdvance();
            currentLevel = nextLevel;
        }

        return new Result(new ArrayList<>(downloaded), errors);
    }

    /**
     * {@inheritDoc}
     */

    @Override
    public void close() {
        downloadersPool.shutdownNow(); // :NOTE: shutdown() + awaitTermination(...)
        extractorsPool.shutdownNow();
    }

    public static void main(String... args) {
        if (args.length < 1 || args.length > 5) {
            System.err.println("wrong args");
        }
        String url = args[0];

        try {
            int depth = (args.length >= 2 ? Integer.parseInt(args[1]) : 5);
            int downloaders = (args.length >= 3 ? Integer.parseInt(args[2]) : 5);
            int extractors = (args.length >= 4 ? Integer.parseInt(args[3]) : 5);
            int perHost = (args.length == 5 ? Integer.parseInt(args[4]) : 5);
            try (Crawler crawler = new WebCrawler(new CachingDownloader(5), downloaders, extractors, perHost)) {
                Result result = crawler.download(url, depth);
                result.downloaded().forEach(System.out::println);
                result.errors().forEach((x, y) -> System.err.println(x + " : " + y.getMessage()));
            } catch (IOException e) {
                System.err.println(e.getMessage());
            }

        } catch (NumberFormatException e) {
            System.err.println("wrong args");
        }
    }
}