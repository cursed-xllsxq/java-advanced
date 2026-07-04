package info.kgeorgiy.ja.kamaletdinov.walk;

import java.io.IOException;
import java.io.InputStream;

public abstract class AbstractFNV<T> implements Hasher {
    protected abstract T getStartValue();

    protected abstract T getPrime();

    protected abstract T multiply(T a, T b);

    protected abstract T xor(T a, int b);

    @Override
    public String get(InputStream in) {
        final T FNV_PRIME = getPrime();
        T hash = getStartValue();
        int b;
        while (true) {
            try {
                if (!((b = in.read()) >= 0)) break;
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            hash = multiply(hash, FNV_PRIME);

            hash = xor(hash, b);
        }
        return hashToString(hash);
    }

    abstract String hashToString(T hash);

}
//
//test23_veryLargeFile() done in 364ms
//    === test30_missingFiles()
//test30_missingFiles() done in 30ms
//    === test31_invalidFiles()
//Nul character not allowed: /..//...
//Nul character not allowed: /..//...2
//Nul character not allowed: /..//...
//Nul character not allowed: /..//...2
//test31_invalidFiles() done in 31ms
//    === test40_errorReading()
//test40_errorReading() done in 31ms
//    === test45_partiallyMissingFiles()
//test45_partiallyMissingFiles() done in 168ms
//    === test46_filesAndDirs()
//test46_filesAndDirs() done in 113ms
//    === test50_whitespaceSupport()
//test50_whitespaceSupport() done in 63ms
//    === test51_dirSupport()
//test51_dirSupport() done in 64ms
//    === test52_dirsSupport()
//test52_dirsSupport() done in 58ms
//    === test53_dirsHash()
//test53_dirsHash() done in 92ms
//    === test55_chineseSupport()
//test55_chineseSupport() done in 66ms
//    === test56_emojiSupport()
//test56_emojiSupport() done in 66ms
//    === test60_noInput()
//XBYzEUxR4mFxbBAUv7C5LGyiJNDE9Y
//test60_noInput() done in 1ms
//    === test61_invalidInput()
//test61_invalidInput() done in 8ms
//    === test62_invalidOutput()
//__Test__Walk__: Is a directory
//Nul character not allowed: *
//__Test__Walk__/test62_invalidOutput()
//test62_invalidOutput() done in 9ms
//    === test63_invalidFiles()
//Nul character not allowed: __Test__Walk__/test63_invalidFiles()/\\\******\*\\\
//Nul character not allowed: __Test__Walk__/test63_invalidFiles()/\\\******\*\\\
//test63_invalidFiles() done in 13ms
//    === test70_singleArgument()
//Usage: <input path> <output path> [hash type]
//test70_singleArgument() done in 2ms
//    === test70_singleRecursion()
//test70_singleRecursion() done in 372ms
//    === test71_noArguments()
//Usage: <input path> <output path> [hash type]
//test71_noArguments() done in 1ms
//    === test72_nullArguments()
//Usage: <input path> <output path> [hash type]
//test72_nullArguments() done in 1ms
//    === test73_firstArgumentNull()
//Usage: <input path> <output path> [hash type]
//test73_firstArgumentNull() done in 1ms
//    === test74_secondArgumentNull()
//Usage: <input path> <output path> [hash type]
//test74_secondArgumentNull() done in 1ms
//    === test75_threeArguments()
//test75_threeArguments() done in 5ms
//    === test80_doubleRecursion()
//test80_doubleRecursion() done in 767ms
//ERROR: Test AdvancedWalkTest.test61_invalidInput() failed: Error thrown
//
//java.lang.AssertionError: Error thrown
//at info.kgeorgiy.java.advanced.walk/info.kgeorgiy.java.advanced.walk.WalkUtil.run(WalkUtil.java:174)
//at info.kgeorgiy.java.advanced.walk/info.kgeorgiy.java.advanced.walk.WalkTest.test61_invalidInput(WalkTest.java:155)
//at java.base/java.lang.reflect.Method.invoke(Method.java:565)
//at java.base/java.util.ArrayList.forEach(ArrayList.java:1604)
//at java.base/java.util.ArrayList.forEach(ArrayList.java:1604)
//Caused by: java.io.UncheckedIOException: java.io.IOException: Is a directory
//at java.base/java.nio.file.FileChannelLinesSpliterator.readLine(FileChannelLinesSpliterator.java:189)
//at java.base/java.nio.file.FileChannelLinesSpliterator.forEachRemaining(FileChannelLinesSpliterator.java:129)
//at java.base/java.util.stream.ReferencePipeline$Head.forEach(ReferencePipeline.java:803)
//at info.kgeorgiy.ja.kamaletdinov.walk.RecursiveWalk.calculateHashAndWrite(RecursiveWalk.java:45)
//at info.kgeorgiy.ja.kamaletdinov.walk.RecursiveWalk.main(RecursiveWalk.java:25)
//at java.base/java.lang.reflect.Method.invoke(Method.java:565)
//at info.kgeorgiy.java.advanced.walk/info.kgeorgiy.java.advanced.walk.WalkUtil.run(WalkUtil.java:170)
//        ... 4 more
//Caused by: java.io.IOException: Is a directory
//at java.base/sun.nio.ch.UnixFileDispatcherImpl.pread0(Native Method)
//at java.base/sun.nio.ch.UnixFileDispatcherImpl.pread(UnixFileDispatcherImpl.java:57)
//at java.base/sun.nio.ch.IOUtil.readIntoNativeBuffer(IOUtil.java:339)
//at java.base/sun.nio.ch.IOUtil.read(IOUtil.java:307)
//at java.base/sun.nio.ch.IOUtil.read(IOUtil.java:284)
//at java.base/sun.nio.ch.FileChannelImpl.readInternal(FileChannelImpl.java:1198)
//at java.base/sun.nio.ch.FileChannelImpl.implRead(FileChannelImpl.java:1170)
//at java.base/sun.nio.ch.FileChannelImpl.read(FileChannelImpl.java:1152)
//at java.base/java.nio.file.FileChannelLinesSpliterator$1.read(FileChannelLinesSpliterator.java:153)
//at java.base/sun.nio.cs.StreamDecoder.readBytes(StreamDecoder.java:270)
//at java.base/sun.nio.cs.StreamDecoder.implRead(StreamDecoder.java:322)
//at java.base/sun.nio.cs.StreamDecoder.read(StreamDecoder.java:186)
//at java.base/java.io.BufferedReader.fill(BufferedReader.java:166)
//at java.base/java.io.BufferedReader.readLine(BufferedReader.java:333)
//at java.base/java.io.BufferedReader.readLine(BufferedReader.java:400)
//at java.base/java.nio.file.FileChannelLinesSpliterator.readLine(FileChannelLinesSpliterator.java:187)
//        ... 10 more