package com.etendoerp.copilot.startup;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Properties;

import org.codehaus.jettison.json.JSONArray;
import org.codehaus.jettison.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.openbravo.base.session.OBPropertiesProvider;
import org.openbravo.dal.service.OBDal;

import com.etendoerp.copilot.data.CopilotApp;
import com.etendoerp.copilot.process.SyncAssistant;

/**
 * Tests the opt-out of the automatic role access granted by the startup synchronization.
 */
public class CopilotSyncStartupRoleAccessGrantTest {

  private static final String APP_ID = "754AAD00000000000000000000000000";

  @Test
  public void grantIsEnabledWhenPropertyIsMissing() {
    try (MockedStatic<OBPropertiesProvider> provider = mockProperties(new Properties())) {
      assertTrue(CopilotSyncStartup.isRoleAccessGrantEnabled());
    }
  }

  @Test
  public void grantIsDisabledWhenPropertyIsFalse() {
    Properties props = new Properties();
    props.setProperty(CopilotSyncStartup.GRANT_ROLE_ACCESS_PROPERTY, "false");
    try (MockedStatic<OBPropertiesProvider> provider = mockProperties(props)) {
      assertFalse(CopilotSyncStartup.isRoleAccessGrantEnabled());
    }
  }

  @Test
  public void grantIsEnabledWhenPropertyIsTrue() {
    Properties props = new Properties();
    props.setProperty(CopilotSyncStartup.GRANT_ROLE_ACCESS_PROPERTY, "true");
    try (MockedStatic<OBPropertiesProvider> provider = mockProperties(props)) {
      assertTrue(CopilotSyncStartup.isRoleAccessGrantEnabled());
    }
  }

  @Test
  public void skipFlagDoesNotTouchRoleAccess() throws Exception {
    JSONObject content = contentWithApp();
    content.put(SyncAssistant.SKIP_ROLE_ACCESS, true);
    try (MockedStatic<OBDal> obDal = mockStatic(OBDal.class)) {
      new CopilotSyncStartup().grantClientAdminRoleAccessIfEnabled(content);
      obDal.verifyNoInteractions();
    }
  }

  @Test
  public void withoutSkipFlagRoleAccessIsChecked() throws Exception {
    JSONObject content = contentWithApp();
    OBDal dal = mock(OBDal.class);
    when(dal.get(any(Class.class), anyString())).thenReturn(null);
    try (MockedStatic<OBDal> obDal = mockStatic(OBDal.class)) {
      obDal.when(OBDal::getInstance).thenReturn(dal);
      new CopilotSyncStartup().grantClientAdminRoleAccessIfEnabled(content);
      verify(dal).get(CopilotApp.class, APP_ID);
      verify(dal).flush();
    }
  }

  private static JSONObject contentWithApp() throws Exception {
    JSONObject content = new JSONObject();
    content.put("recordIds", new JSONArray().put(APP_ID));
    return content;
  }

  private static MockedStatic<OBPropertiesProvider> mockProperties(Properties props) {
    OBPropertiesProvider instance = mock(OBPropertiesProvider.class);
    when(instance.getOpenbravoProperties()).thenReturn(props);
    MockedStatic<OBPropertiesProvider> provider = mockStatic(OBPropertiesProvider.class);
    provider.when(OBPropertiesProvider::getInstance).thenReturn(instance);
    return provider;
  }
}
