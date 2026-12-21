package com.etendoerp.copilot.process;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.codehaus.jettison.json.JSONObject;
import org.junit.jupiter.api.Test;

/**
 * Tests that a synchronization request can ask SyncAssistant not to grant the current role access
 * to the synchronized agents.
 */
public class SyncAssistantRoleAccessFlagTest {

  @Test
  public void grantsCurrentRoleAccessByDefault() throws Exception {
    assertTrue(SyncAssistant.mustGrantCurrentRoleAccess(new JSONObject("{\"recordIds\":[]}")));
  }

  @Test
  public void skipsCurrentRoleAccessWhenRequested() throws Exception {
    JSONObject request = new JSONObject("{\"recordIds\":[]}");
    request.put(SyncAssistant.SKIP_ROLE_ACCESS, true);
    assertFalse(SyncAssistant.mustGrantCurrentRoleAccess(request));
  }
}
