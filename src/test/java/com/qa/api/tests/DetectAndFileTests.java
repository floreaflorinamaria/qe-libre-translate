package com.qa.api.tests;

import com.qa.api.client.FileClient;
import com.qa.api.data.TestData;
import com.qa.api.data.TestFiles;
import com.qa.api.support.BaseApiTest;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.testng.annotations.Test;

import java.io.File;
import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

public class DetectAndFileTests extends BaseApiTest {

    private final FileClient files = new FileClient();

    @Test(groups = {"it2", "p1"}, description = "TRN-01 – /detect returns a list of {confidence 0..100, language}")
    public void detectReturnsLanguageCandidates() {
        Response r = client.detect(Map.of("q", TestData.FRENCH_SENTENCE));
        assertThat(r.statusCode()).as(r.asString()).isEqualTo(200);
        r.then().contentType("application/json").body(matchesJsonSchemaInClasspath("schemas/detections.json"));
        assertThat(r.jsonPath().getString("[0].language")).as(r.asString()).isEqualTo("fr");
    }

    @Test(groups = {"it2", "p1"}, description = "INT-01 – translate_file returns a URL that serves the translated file")
    public void translatedFileCanBeDownloaded() {
        String source = "Good morning, my friend. The house is green.";
        Response upload = files.translateFile(TestFiles.withContent(".txt", source), "en", "es");
        assertThat(upload.statusCode()).as(upload.asString()).isEqualTo(200);
        upload.then().body(matchesJsonSchemaInClasspath("schemas/translate-file.json"));

        Response download = files.download(upload.jsonPath().getString("translatedFileUrl"));
        SoftAssertions soft = new SoftAssertions();
        soft.assertThat(download.statusCode()).as(download.asString()).isEqualTo(200);
        soft.assertThat(download.contentType()).startsWith("text/plain");
        soft.assertThat(download.asString()).as("translated content").isNotBlank().isNotEqualTo(source);
        soft.assertAll();
    }

    @Test(groups = {"it2", "p1"}, description = "NEG-01 – unsupported file type is rejected with 400 and an error body")
    public void unsupportedFileTypeIsRejected() {
        File exe = TestFiles.withContent(".exe", "MZ not really an executable");
        assertError400(files.translateFile(exe, "en", "es"));
    }

    @Test(groups = {"it2", "p1", "known-bug"}, description = "NEG-01 [DEF-001] – downloading an unknown file name returns 404")
    public void unknownDownloadReturns404() {
        Response r = files.downloadByName(TestData.unique("missing") + ".txt");
        assertThat(r.statusCode()).as(r.asString()).isEqualTo(404);
    }
}
