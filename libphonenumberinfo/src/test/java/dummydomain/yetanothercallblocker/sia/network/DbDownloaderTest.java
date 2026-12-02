package dummydomain.yetanothercallblocker.sia.network;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class DbDownloaderTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void acceptsEntriesInsideBaseDir() throws IOException {
        File base = tmp.newFolder("sia-tmp");
        assertEquals(new File(base, "data_slice_1.dat"),
                DbDownloader.resolveEntry(base, "data_slice_1.dat"));
        assertEquals(new File(base, "sia/"), DbDownloader.resolveEntry(base, "sia/"));
        assertEquals(new File(base, "sia/x.dat"), DbDownloader.resolveEntry(base, "sia/x.dat"));
        // new File(parent, "/abs") resolves under parent, so a leading "/" can't escape base.
        assertEquals(new File(base, "etc/passwd").getCanonicalFile(),
                DbDownloader.resolveEntry(base, "/etc/passwd").getCanonicalFile());
    }

    @Test
    public void rejectsTraversalNames() throws IOException {
        File base = tmp.newFolder("sia-tmp");
        String[] bad = {
                "../shared_prefs/x.xml", "sia/../../x", "..", "../", "./", "",
                "../sia-tmp-evil/x", "a\0b",
        };
        for (String name : bad) {
            try {
                DbDownloader.resolveEntry(base, name);
                fail("accepted: " + name);
            } catch (IOException expected) {
                // ok
            }
        }
    }
}
