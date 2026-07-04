package info.kgeorgiy.ja.kamaletdinov.walk;

import java.nio.file.Path;

interface FilePayload<T extends Path> {
    void work(T path) throws FilePayloadException;

    void workOnFail(T path) throws FilePayloadException;
}