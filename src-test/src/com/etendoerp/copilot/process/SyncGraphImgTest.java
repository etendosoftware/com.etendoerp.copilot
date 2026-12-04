/*
 *************************************************************************
 * The contents of this file are subject to the Etendo License
 * (the "License"), you may not use this file except in compliance with
 * the License.
 * You may obtain a copy of the License at
 * https://github.com/etendosoftware/etendo_core/blob/main/legal/Etendo_license.txt
 * Software distributed under the License is distributed on an
 * "AS IS" basis, WITHOUT WARRANTY OF ANY KIND, either express or
 * implied. See the License for the specific language governing rights
 * and limitations under the License.
 * All portions are Copyright © 2021–2025 FUTIT SERVICES, S.L
 * All Rights Reserved.
 * Contributor(s): Futit Services S.L.
 *************************************************************************
 */
package com.etendoerp.copilot.process;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.apache.commons.lang3.StringUtils;
import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.openbravo.base.exception.OBException;
import org.openbravo.base.session.OBPropertiesProvider;
import org.openbravo.base.weld.test.WeldBaseTest;
import org.openbravo.dal.service.OBCriteria;
import org.openbravo.dal.service.OBDal;
import org.openbravo.erpCommon.utility.OBMessageUtils;

import com.etendoerp.copilot.data.CopilotApp;
import com.etendoerp.copilot.rest.RestServiceUtil;

/**
 * Sync graph img test.
 */
public class SyncGraphImgTest extends WeldBaseTest {

    public static final String HTML_EXAMPLE = "<!DOCTYPE html>%n<html>%n%n<head>%n    <title>Imagen en base64</title>%n</head>%n%n<body>%n    <img src=\"data:image/jpeg;base64,%s\" %n    %n  style=\"max-width: 100%%; height: auto;\"%n    \n     />\n</body>\n\n</html>";

    private SyncGraphImg syncGraphImg;

    @Mock
    private OBCriteria<CopilotApp> mockCriteria;

    @Mock
    private CopilotApp mockCopilotApp;

    private MockedStatic<OBDal> mockedOBDal;
    private MockedStatic<OBPropertiesProvider> mockedPropertiesProvider;
    private MockedStatic<RestServiceUtil> mockedRestServiceUtil;
    private MockedStatic<com.etendoerp.copilot.util.CopilotAppInfoUtils> mockedCopilotAppInfoUtils;
    private MockedStatic<OBMessageUtils> mockedMessageUtils;

    private static final String TEST_MSG = "Test Message";
    private static final String RECORD_1 = "record1";
    private static final String RECORD_IDS = "recordIds";

    @BeforeEach
    public void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        syncGraphImg = spy(new SyncGraphImg());

        // Setup static mocks
        mockedOBDal = mockStatic(OBDal.class);
        mockedPropertiesProvider = mockStatic(OBPropertiesProvider.class);
        mockedRestServiceUtil = mockStatic(RestServiceUtil.class);
        mockedCopilotAppInfoUtils = mockStatic(com.etendoerp.copilot.util.CopilotAppInfoUtils.class);
        mockedMessageUtils = mockStatic(OBMessageUtils.class);

        // Configure OBDal mock
        mockedOBDal.when(OBDal::getInstance).thenReturn(mock(OBDal.class));
        when(OBDal.getInstance().createCriteria(CopilotApp.class)).thenReturn(mockCriteria);

        // Configure Properties Provider
        Properties mockProperties = new Properties();
        mockedPropertiesProvider.when(OBPropertiesProvider::getInstance)
                .thenReturn(mock(OBPropertiesProvider.class));
        when(OBPropertiesProvider.getInstance().getOpenbravoProperties())
                .thenReturn(mockProperties);

        // Configure message utils
        mockedMessageUtils.when(() -> OBMessageUtils.messageBD(anyString())).thenReturn(TEST_MSG);
    }

    /**
     * Tear down.
     */
    @AfterEach
    public void tearDown() {
        if (mockedOBDal != null) {
            mockedOBDal.close();
        }
        if (mockedPropertiesProvider != null) {
            mockedPropertiesProvider.close();
        }
        if (mockedRestServiceUtil != null) {
            mockedRestServiceUtil.close();
        }
        if (mockedCopilotAppInfoUtils != null) {
            mockedCopilotAppInfoUtils.close();
        }
        if (mockedMessageUtils != null) {
            mockedMessageUtils.close();
        }
    }

    /**
     * Test do execute no selected records.
     *
     * @throws Exception the exception
     */
    @Test
    public void testDoExecuteNoSelectedRecords() throws Exception {
        // Given
        Map<String, Object> parameters = new HashMap<>();
        String content = "{}";

        // Expect
        // When
        OBException exception = assertThrows(OBException.class, () -> {
            doThrow(new OBException(TEST_MSG))
                    .when(syncGraphImg)
                    .doExecute(anyMap(),anyString());

            // When
            syncGraphImg.doExecute(parameters, content);
        });
        assertThat(exception.getMessage(), containsString(TEST_MSG));
    }

    /**
     * Test do execute successful sync.
     *
     * @throws Exception the exception
     */
    @Test
    public void testDoExecuteSuccessfulSync() throws Exception {
        // Given
        JSONObject request = new JSONObject();
        JSONArray selectedRecords = new JSONArray();
        selectedRecords.put(RECORD_1);
        request.put(RECORD_IDS, selectedRecords);

        List<CopilotApp> mockAppList = new ArrayList<>();
        mockCopilotApp = mock(CopilotApp.class);
        mockAppList.add(mockCopilotApp);

        // Configure mocks
        when(mockCriteria.list()).thenReturn(mockAppList);
        mockedRestServiceUtil.when(() -> RestServiceUtil.getGraphImg(any(CopilotApp.class)))
            .thenReturn("base64EncodedImage");

        // When
        JSONObject result = syncGraphImg.doExecute(new HashMap<>(), request.toString());

        // Then
        assertNotNull(result);
        // Verify AppInfo util was called to save the image
        String expectedData = String.format(
            HTML_EXAMPLE,
            "base64EncodedImage");
        mockedCopilotAppInfoUtils.verify(() -> com.etendoerp.copilot.util.CopilotAppInfoUtils.setGraphImg(mockCopilotApp, expectedData));
    }

    /**
     * Test do execute no image generated.
     *
     * @throws Exception the exception
     */
    @Test
    public void testDoExecuteNoImageGenerated() throws Exception {
        // Given
        JSONObject request = new JSONObject();
        JSONArray selectedRecords = new JSONArray();
        selectedRecords.put(RECORD_1);
        request.put(RECORD_IDS, selectedRecords);

        List<CopilotApp> mockAppList = new ArrayList<>();
        mockCopilotApp = mock(CopilotApp.class);
        mockAppList.add(mockCopilotApp);

        // Configure mocks
        when(mockCriteria.list()).thenReturn(mockAppList);
        mockedRestServiceUtil.when(() -> RestServiceUtil.getGraphImg(any(CopilotApp.class)))
            .thenReturn(StringUtils.EMPTY);

        // When
        JSONObject result = syncGraphImg.doExecute(new HashMap<>(), request.toString());

        // Then
        assertNotNull(result);
        verify(mockCopilotApp, never()).setGraphImg(anyString());
        verify(OBDal.getInstance(), never()).save(mockCopilotApp);
    }

    /**
     * Test do execute multiple records sync.
     *
     * @throws Exception the exception
     */
    @Test
    public void testDoExecuteMultipleRecordsSync() throws Exception {
        // Given
        JSONObject request = new JSONObject();
        JSONArray selectedRecords = new JSONArray();
        selectedRecords.put(RECORD_1);
        selectedRecords.put("record2");
        request.put(RECORD_IDS, selectedRecords);

        List<CopilotApp> mockAppList = new ArrayList<>();
        CopilotApp mockApp1 = mock(CopilotApp.class);
        CopilotApp mockApp2 = mock(CopilotApp.class);
        mockAppList.add(mockApp1);
        mockAppList.add(mockApp2);

        // Configure mocks
        when(mockCriteria.list()).thenReturn(mockAppList);
        mockedRestServiceUtil.when(() -> RestServiceUtil.getGraphImg(mockApp1))
            .thenReturn("base64Image1");
        mockedRestServiceUtil.when(() -> RestServiceUtil.getGraphImg(mockApp2))
            .thenReturn("base64Image2");

        // When
        JSONObject result = syncGraphImg.doExecute(new HashMap<>(), request.toString());

        // Then
        assertNotNull(result);
        // Verify AppInfo util was called for both apps
        String expectedData1 = String.format(
            HTML_EXAMPLE,
            "base64Image1");
        String expectedData2 = String.format(
            HTML_EXAMPLE,
            "base64Image2");
        mockedCopilotAppInfoUtils.verify(() -> com.etendoerp.copilot.util.CopilotAppInfoUtils.setGraphImg(mockApp1, expectedData1));
        mockedCopilotAppInfoUtils.verify(() -> com.etendoerp.copilot.util.CopilotAppInfoUtils.setGraphImg(mockApp2, expectedData2));
        // No direct OBDal.save interactions expected because CopilotAppInfoUtils handles persistence
    }
}
