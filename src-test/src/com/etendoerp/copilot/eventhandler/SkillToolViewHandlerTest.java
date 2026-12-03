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
package com.etendoerp.copilot.eventhandler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.openbravo.base.exception.OBException;
import org.openbravo.base.model.Entity;
import org.openbravo.base.model.ModelProvider;
import org.openbravo.base.weld.test.WeldBaseTest;
import org.openbravo.client.kernel.event.EntityDeleteEvent;
import org.openbravo.client.kernel.event.EntityNewEvent;
import org.openbravo.client.kernel.event.EntityPersistenceEvent;
import org.openbravo.client.kernel.event.EntityUpdateEvent;
import org.openbravo.dal.core.OBContext;
import org.openbravo.dal.service.OBDal;
import org.openbravo.erpCommon.utility.OBMessageUtils;
import org.openbravo.model.ad.system.Client;

import com.etendoerp.copilot.data.CopilotAppTool;
import com.etendoerp.copilot.data.TeamMember;
import com.etendoerp.copilot.data.CopilotApp;
import org.openbravo.model.ad.system.Language;

import java.lang.reflect.Method;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Skill tool view handler test.
 */
public class SkillToolViewHandlerTest extends WeldBaseTest {


    private SkillToolViewHandler handler;
    private MockedStatic<OBDal> mockedOBDal;
    private MockedStatic<ModelProvider> mockedModelProvider;
    private MockedStatic<OBContext> mockedOBContext;
    private AutoCloseable mocks;
    private MockedStatic<OBMessageUtils> mockedOBMessageUtils;

    @Mock
    private EntityUpdateEvent updateEvent;
    @Mock
    private EntityNewEvent newEvent;
    @Mock
    private EntityDeleteEvent deleteEvent;
    @Mock
    private CopilotAppTool copilotAppTool;
    @Mock
    private TeamMember teamMember;
    @Mock
    private CopilotApp copilotApp;
    @Mock
    private Client client;
    @Mock
    private OBDal obDal;
    @Mock
    private OBContext obContext;
    @Mock
    private ModelProvider modelProvider;
    @Mock
    private Entity entity;

    @BeforeEach
    public void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        handler = new SkillToolViewHandler() {
            protected boolean isValidEvent(EntityPersistenceEvent event) {
                return true;
            }
        };

        // Setup static mocks
        mockedOBDal = mockStatic(OBDal.class);
        mockedModelProvider = mockStatic(ModelProvider.class);
        mockedOBContext = mockStatic(OBContext.class);
        mockedOBMessageUtils = mockStatic(OBMessageUtils.class);

        // Configure static mocks
        mockedOBDal.when(OBDal::getInstance).thenReturn(obDal);
        mockedModelProvider.when(ModelProvider::getInstance).thenReturn(modelProvider);
        mockedOBContext.when(OBContext::getOBContext).thenReturn(obContext);

        // Configure common mock behavior
        when(modelProvider.getEntity(CopilotAppTool.class)).thenReturn(entity);
        when(modelProvider.getEntity(TeamMember.class)).thenReturn(entity);
        when(obContext.getCurrentClient()).thenReturn(client);

        // Mock OBContext.getLanguage() to return a valid Language object
        Language mockLanguage = mock(Language.class);
        when(mockLanguage.getId()).thenReturn("en_US");
        when(obContext.getLanguage()).thenReturn(mockLanguage);
    }

    /**
     * Tear down.
     *
     * @throws Exception the exception
     */
    @AfterEach
    public void tearDown() throws Exception {
        if (mockedOBDal != null) {
            mockedOBDal.close();
        }
        if (mockedModelProvider != null) {
            mockedModelProvider.close();
        }
        if (mockedOBContext != null) {
            mockedOBContext.close();
        }
        if (mockedOBMessageUtils != null) {
            mockedOBMessageUtils.close();
        }
        if (mocks != null) {
            mocks.close();
        }
    }

    /**
     * Test on update valid copilot app tool same client.
     */
    @Test
    public void testOnUpdateValidCopilotAppToolSameClient() {
        // Given
        String clientId = "100";
        when(updateEvent.getTargetInstance()).thenReturn(copilotAppTool);
        when(copilotAppTool.getCopilotApp()).thenReturn(copilotApp);
        when(copilotApp.getClient()).thenReturn(client);
        when(client.getId()).thenReturn(clientId);
        when(obDal.get(Client.class, clientId)).thenReturn(client);
        when(obContext.getCurrentClient()).thenReturn(client);

        // When
        handler.onUpdate(updateEvent);

        // Then
        verify(obDal).get(Client.class, clientId);
    }

    /**
     * Test on update valid team member same client.
     */
    @Test
    public void testOnUpdateValidTeamMemberSameClient() {
        // Given
        String clientId = "100";
        when(updateEvent.getTargetInstance()).thenReturn(teamMember);
        when(teamMember.getCopilotApp()).thenReturn(copilotApp);
        when(copilotApp.getClient()).thenReturn(client);
        when(client.getId()).thenReturn(clientId);
        when(obDal.get(Client.class, clientId)).thenReturn(client);
        when(obContext.getCurrentClient()).thenReturn(client);

        // When
        handler.onUpdate(updateEvent);

        // Then
        verify(obDal).get(Client.class, clientId);
    }

    /**
     * Test on update different client throws exception.
     */
    @Test
    public void testOnUpdateDifferentClientThrowsException() {
        // Given
        String currentClientId = "100";
        String differentClientId = "200";
        Client differentClient = mock(Client.class);
        
        when(updateEvent.getTargetInstance()).thenReturn(copilotAppTool);
        when(copilotAppTool.getCopilotApp()).thenReturn(copilotApp);
        when(copilotApp.getClient()).thenReturn(differentClient);
        when(differentClient.getId()).thenReturn(differentClientId);
        when(client.getId()).thenReturn(currentClientId);
        when(obDal.get(Client.class, differentClientId)).thenReturn(differentClient);

        mockedOBMessageUtils.when(() -> OBMessageUtils.messageBD("ETCOP_errorClient"))
                .thenReturn("The current role does not have permission to modify, add or delete the assistant settings.");

        // When
        OBException exception = assertThrows(OBException.class, () -> handler.onUpdate(updateEvent));
        assertThat(exception.getMessage(), containsString("The current role does not have permission to modify, add or delete the assistant settings."));
    }

    /**
     * Test on save valid copilot app tool same client.
     */
    @Test
    public void testOnSaveValidCopilotAppToolSameClient() {
        // Given
        String clientId = "100";
        when(newEvent.getTargetInstance()).thenReturn(copilotAppTool);
        when(copilotAppTool.getCopilotApp()).thenReturn(copilotApp);
        when(copilotApp.getClient()).thenReturn(client);
        when(client.getId()).thenReturn(clientId);
        when(obDal.get(Client.class, clientId)).thenReturn(client);
        when(obContext.getCurrentClient()).thenReturn(client);

        // When
        handler.onSave(newEvent);

        // Then
        verify(obDal).get(Client.class, clientId);
    }

    /**
     * Test on delete valid copilot app tool same client.
     */
    @Test
    public void testOnDeleteValidCopilotAppToolSameClient() {
        // Given
        String clientId = "100";
        when(deleteEvent.getTargetInstance()).thenReturn(copilotAppTool);
        when(copilotAppTool.getCopilotApp()).thenReturn(copilotApp);
        when(copilotApp.getClient()).thenReturn(client);
        when(client.getId()).thenReturn(clientId);
        when(obDal.get(Client.class, clientId)).thenReturn(client);
        when(obContext.getCurrentClient()).thenReturn(client);

        // When
        handler.onDelete(deleteEvent);

        // Then
        verify(obDal).get(Client.class, clientId);
    }

    /**
     * Test on delete null client throws exception.
     */
    @Test
    public void testOnDeleteNullClientThrowsException() {
        // Given
        String clientId = "100";
        when(deleteEvent.getTargetInstance()).thenReturn(copilotAppTool);
        when(copilotAppTool.getCopilotApp()).thenReturn(copilotApp);
        when(copilotApp.getClient()).thenReturn(client);
        when(client.getId()).thenReturn(clientId);
        when(obDal.get(Client.class, clientId)).thenReturn(null);

        mockedOBMessageUtils.when(() -> OBMessageUtils.messageBD("ETCOP_errorClient"))
                .thenReturn("The current role does not have permission to modify, add or delete the assistant settings.");

        // When
        OBException exception = assertThrows(OBException.class, () -> handler.onDelete(deleteEvent));
        assertThat(exception.getMessage(), containsString("The current role does not have permission to modify, add or delete the assistant settings."));
    }
}
