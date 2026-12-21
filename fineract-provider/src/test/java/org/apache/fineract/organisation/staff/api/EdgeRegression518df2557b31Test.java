package org.apache.fineract.organisation.staff.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.function.Supplier;

import org.apache.fineract.command.core.CommandDispatcher;
import org.apache.fineract.infrastructure.bulkimport.service.BulkImportWorkbookPopulatorService;
import org.apache.fineract.organisation.office.service.OfficeReadPlatformService;
import org.apache.fineract.organisation.staff.command.StaffUploadCommand;
import org.apache.fineract.organisation.staff.data.StaffUpdateResponse;
import org.apache.fineract.organisation.staff.service.StaffReadService;
import org.glassfish.jersey.media.multipart.FormDataContentDisposition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EdgeRegression518df2557b31Test {

    @Mock
    private StaffReadService readPlatformService;

    @Mock
    private OfficeReadPlatformService officeReadPlatformService;

    @Mock
    private BulkImportWorkbookPopulatorService bulkImportWorkbookPopulatorService;

    @Mock
    private CommandDispatcher dispatcher;

    @InjectMocks
    private StaffApiResource staffApiResource;

    private StaffUpdateResponse staffUpdateResponse;
    private final Long resourceId = 123L;

    @BeforeEach
    void setUp() {
        staffUpdateResponse = new StaffUpdateResponse();
        staffUpdateResponse.setResourceId(resourceId);
    }

    @Test
    void testPostTemplateReturnsStaffUpdateResponseAsJson() {
        // Given
        InputStream inputStream = new ByteArrayInputStream("test content".getBytes());
        // FormDataContentDisposition does not have a builder in the version used here
        // We will mock it instead to avoid compilation errors
        FormDataContentDisposition fileDetail = org.mockito.Mockito.mock(FormDataContentDisposition.class);
        
        String locale = "en";
        String dateFormat = "dd-MM-yyyy";

        when(dispatcher.dispatch(any(StaffUploadCommand.class))).thenReturn(() -> staffUpdateResponse);

        // When
        Object result = staffApiResource.postTemplate(inputStream, fileDetail, locale, dateFormat);

        // Then
        // The bug causes the method to return Long instead of StaffUpdateResponse.
        // If the bug is present, result will be a Long. If fixed, it will be StaffUpdateResponse.
        assertTrue(result instanceof StaffUpdateResponse, "The response should be an instance of StaffUpdateResponse to ensure a valid JSON body is returned");
        assertEquals(resourceId, ((StaffUpdateResponse) result).getResourceId());
    }
}
