package info.kgeorgiy.ja.kamaletdinov.walk;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

public interface Hasher {
    String get(InputStream in) ;
    String getZero() ;
}
