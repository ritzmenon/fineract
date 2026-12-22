package org.apache.fineract.portfolio.charge.service;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Optional;
import org.apache.fineract.accounting.glaccount.domain.GLAccountRepositoryWrapper;
import org.apache.fineract.infrastructure.entityaccess.service.FineractEntityAccessUtil;
import org.apache.fineract.infrastructure.security.service.PlatformSecurityContext;
import org.apache.fineract.portfolio.charge.domain.Charge;
import org.apache.fineract.portfolio.charge.domain.ChargeRepository;
import org.apache.fineract.portfolio.charge.exception.ChargeCannotBeDeletedException;
import org.apache.fineract.portfolio.charge.serialization.ChargeDefinitionCommandFromApiJsonDeserializer;
import org.apache.fineract.portfolio.loanproduct.domain.LoanProductRepository;
import org.apache.fineract.portfolio.paymenttype.domain.PaymentTypeRepository;
import org.apache.fineract.portfolio.tax.domain.TaxGroupRepositoryWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class EdgeRegressionbb27d1748533Test {

    @Mock
    private PlatformSecurityContext context;
    @Mock
    private ChargeDefinitionCommandFromApiJsonDeserializer fromApiJsonDeserializer;
    @Mock
    private ChargeRepository chargeRepository;
    @Mock
    private LoanProductRepository loanProductRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private FineractEntityAccessUtil fineractEntityAccessUtil;
    @Mock
    private GLAccountRepositoryWrapper glAccountRepository;
    @Mock
    private TaxGroupRepositoryWrapper taxGroupRepository;
    @Mock
    private PaymentTypeRepository paymentTypeRepository;

    @InjectMocks
    private ChargeWritePlatformServiceJpaRepositoryImpl subject;

    @Mock
    private Charge charge;

    @Test
    void deleteChargeShouldReportSavingsUsageInsteadOfLoanWhenSavingsAccountUsesCharge() {
        Long chargeId = 101L;

        when(chargeRepository.findById(chargeId)).thenReturn(Optional.of(charge));
        when(charge.isDeleted()).thenReturn(false);
        when(loanProductRepository.retrieveLoanProductsByChargeId(chargeId)).thenReturn(Collections.emptyList());
        when(jdbcTemplate.queryForObject(any(String.class), any(Class.class), any(Object[].class))).thenReturn("false", "true");
        when(chargeRepository.isAnyWorkingCapitalLoansAssociateWithThisCharge(chargeId)).thenReturn(Optional.empty());

        ChargeCannotBeDeletedException exception = assertThrows(ChargeCannotBeDeletedException.class,
                () -> subject.deleteCharge(chargeId));

        String message = exception.getDefaultUserMessage();
        assertAll(
                () -> assertTrue(message.toLowerCase().contains("savings"),
                        "Expected delete error to mention savings usage"),
                () -> assertTrue(!message.equals("This charge cannot be deleted, it is already used in loan"),
                        "Expected delete error to not use the generic loan message for savings usage"));
    }

    @Test
    void deleteChargeShouldReportWorkingCapitalUsageInsteadOfLoanWhenWorkingCapitalLoanUsesCharge() {
        Long chargeId = 202L;

        when(chargeRepository.findById(chargeId)).thenReturn(Optional.of(charge));
        when(charge.isDeleted()).thenReturn(false);
        when(loanProductRepository.retrieveLoanProductsByChargeId(chargeId)).thenReturn(Collections.emptyList());
        when(jdbcTemplate.queryForObject(any(String.class), any(Class.class), any(Object[].class))).thenReturn("false", "false");
        when(chargeRepository.isAnyWorkingCapitalLoansAssociateWithThisCharge(chargeId)).thenReturn(Optional.of(1L));

        ChargeCannotBeDeletedException exception = assertThrows(ChargeCannotBeDeletedException.class,
                () -> subject.deleteCharge(chargeId));

        String message = exception.getDefaultUserMessage();
        assertAll(
                () -> assertTrue(message.toLowerCase().contains("working capital"),
                        "Expected delete error to mention working capital loan usage"),
                () -> assertTrue(!message.equals("This charge cannot be deleted, it is already used in loan"),
                        "Expected delete error to not use the generic loan message for working capital usage"));
    }
}
