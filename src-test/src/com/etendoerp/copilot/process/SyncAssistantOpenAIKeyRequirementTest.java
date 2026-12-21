package com.etendoerp.copilot.process;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.openbravo.base.exception.OBException;
import org.openbravo.model.ad.system.Client;

import com.etendoerp.copilot.data.CopilotApp;
import com.etendoerp.copilot.data.CopilotAppSource;
import com.etendoerp.copilot.util.CopilotConstants;
import com.etendoerp.copilot.util.CopilotModelUtils;

/**
 * Tests that the synchronization only requires an OpenAI API key when one of the synchronized
 * agents actually uses OpenAI: an OpenAI provider, or knowledge base files (embeddings).
 */
public class SyncAssistantOpenAIKeyRequirementTest {

  private static final String CLIENT_ID = "23C59575B9CF467C9620760EB255B389";

  private MockedStatic<CopilotModelUtils> modelUtils;

  @BeforeEach
  public void setUp() {
    modelUtils = mockStatic(CopilotModelUtils.class);
  }

  @AfterEach
  public void tearDown() {
    modelUtils.close();
  }

  @Test
  public void multimodelAgentWithGeminiDoesNotRequireKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "gemini");
    assertFalse(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void multimodelAgentWithOpenAIRequiresKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "openai");
    assertTrue(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void agentWithoutProviderRequiresKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_MULTIMODEL, null);
    assertTrue(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void unresolvableModelRequiresKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "gemini");
    modelUtils.when(() -> CopilotModelUtils.getModelProviderResult(app))
        .thenThrow(new OBException("No default CopilotModel found"));
    assertTrue(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void geminiAgentWithKnowledgeBaseRequiresKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "gemini");
    app.getETCOPAppSourceList().add(source(CopilotConstants.FILE_BEHAVIOUR_KB, "0"));
    assertTrue(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void knowledgeBaseOfAnotherClientDoesNotRequireKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "gemini");
    app.getETCOPAppSourceList().add(source(CopilotConstants.FILE_BEHAVIOUR_KB, "OTHER_CLIENT"));
    assertFalse(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void nonKnowledgeBaseSourcesDoNotRequireKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "gemini");
    app.getETCOPAppSourceList().add(source("spec", "0"));
    assertFalse(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void langGraphAgentDoesNotRequireKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_LANGGRAPH, "openai");
    assertFalse(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void langChainAgentRequiresKey() {
    CopilotApp app = agent(CopilotConstants.APP_TYPE_LANGCHAIN, "gemini");
    assertTrue(SyncAssistant.requiresOpenAIKey(List.of(app), CLIENT_ID));
  }

  @Test
  public void oneOpenAIAgentInTheBatchRequiresKey() {
    CopilotApp gemini = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "gemini");
    CopilotApp openai = agent(CopilotConstants.APP_TYPE_MULTIMODEL, "openai");
    assertTrue(SyncAssistant.requiresOpenAIKey(List.of(gemini, openai), CLIENT_ID));
  }

  private CopilotApp agent(String appType, String provider) {
    CopilotApp app = mock(CopilotApp.class);
    when(app.getAppType()).thenReturn(appType);
    when(app.getETCOPAppSourceList()).thenReturn(new ArrayList<>());
    modelUtils.when(() -> CopilotModelUtils.getModelProviderResult(app))
        .thenReturn(new CopilotModelUtils.ModelProviderResult("model", provider));
    return app;
  }

  private CopilotAppSource source(String behaviour, String clientId) {
    CopilotAppSource source = mock(CopilotAppSource.class);
    Client client = mock(Client.class);
    when(client.getId()).thenReturn(clientId);
    when(source.getBehaviour()).thenReturn(behaviour);
    when(source.getClient()).thenReturn(client);
    return source;
  }
}
