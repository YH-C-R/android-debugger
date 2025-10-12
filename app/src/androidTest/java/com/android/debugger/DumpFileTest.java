package com.android.debugger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.android.debugger.develop.FileDump;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

@RunWith(AndroidJUnit4.class)
public class DumpFileTest {

    private File testFile;
    private String testFilePath;
    private final String fakeContent = "This is a fake data line 1.\nLine 2 of fake data.";

    @Before
    public void init() {
        // Get context of the app under test, which can write files
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        testFile = new File(context.getFilesDir(), "test.txt");
        testFilePath = testFile.getAbsolutePath();

        // Write some fake data to the file for our tests to read
        try (FileOutputStream fos = new FileOutputStream(testFile)) {
            fos.write(fakeContent.getBytes());
        } catch (IOException e) {
            // If we can't create the file, something is very wrong with the test setup
            throw new RuntimeException("Failed to create test file", e);
        }
    }

    @After
    public void cleanup() {
        // Delete the file after each test to ensure tests are isolated
        if (testFile != null && testFile.exists()) {
            testFile.delete();
        }
    }

    @Test
    public void loadFile_validPath() {
        FileDump dumpFile = new FileDump();
        // Use the file we created in the @Before method
        boolean result = dumpFile.checkFileExist(testFilePath);

        assertTrue("loadFile should return true for a valid, readable file", result);
    }

    @Test
    public void getFileContent_afterLoadFile_returnsInfo() {
        FileDump dumpFile = new FileDump();
        dumpFile.checkFileExist(testFilePath);

        String content = dumpFile.getFiles();
        assertNotNull(content);
        assertNotEquals("error", content);
    }

    @Test
    public void getFileContent_afterLoadFile_returnContent() {
        FileDump dumpFile = new FileDump();
        dumpFile.checkFileExist(testFilePath);

        String content = dumpFile.getFileContent();
        assertEquals(fakeContent, content);
    }


//    @Test
//    public void reloadFile() {
//
//    }
//
//    @Test
//    public void exportFile() {
//
//    }
//
//    @Test
//    public void saveFilePath() {
//
//    }

}
