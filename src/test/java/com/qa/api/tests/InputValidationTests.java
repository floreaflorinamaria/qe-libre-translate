package com.qa.api.tests;

import com.qa.api.data.TranslateRequests;
import com.qa.api.support.BaseApiTest;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Map;

public class InputValidationTests extends BaseApiTest {

    @DataProvider(parallel = true)
    public Object[][] invalidRequestsP1() {
        return new Object[][]{
                {"VAL-01a q missing", TranslateRequests.without("q")},
                {"VAL-01d unknown target xx", TranslateRequests.with("target", "xx")},
        };
    }

    @DataProvider(parallel = true)
    public Object[][] invalidRequestsP2() {
        return new Object[][]{
                {"VAL-01b source missing", TranslateRequests.without("source")},
                {"VAL-01c target missing", TranslateRequests.without("target")},
                {"VAL-01e target it not loaded", TranslateRequests.with("target", "it")},
                {"VAL-01f format pdf", TranslateRequests.with("format", "pdf")},
                {"VAL-01g empty q", TranslateRequests.with("q", "")},
        };
    }

    @Test(dataProvider = "invalidRequestsP1", groups = {"it1", "p1"},
            description = "VAL-01 – invalid translate input is rejected with 400 and an error body")
    public void invalidInputIsRejected(String label, Map<String, Object> body) {
        assertError400(client.translate(body));
    }

    @Test(dataProvider = "invalidRequestsP2", groups = {"it1", "p2"},
            description = "VAL-01 – invalid translate input is rejected with 400 and an error body")
    public void otherInvalidInputIsRejected(String label, Map<String, Object> body) {
        assertError400(client.translate(body));
    }
}
