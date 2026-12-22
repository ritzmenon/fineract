/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.fineract.interoperation.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import org.apache.fineract.commands.service.PortfolioCommandSourceWritePlatformService;
import org.apache.fineract.infrastructure.configuration.data.GlobalConfigurationPropertyData;
import org.apache.fineract.infrastructure.configuration.domain.ConfigurationDomainService;
import org.apache.fineract.infrastructure.configuration.domain.ConfigurationDomainServiceJpa;
import org.apache.fineract.infrastructure.configuration.domain.GlobalConfigurationRepositoryWrapper;
import org.apache.fineract.infrastructure.configuration.exception.GlobalConfigurationPropertyNotFoundException;
import org.apache.fineract.infrastructure.core.serialization.DefaultToApiJsonSerializer;
import org.apache.fineract.infrastructure.core.service.database.DatabaseSpecificSQLGenerator;
import org.apache.fineract.infrastructure.security.service.PlatformSecurityContext;
import org.apache.fineract.interoperation.domain.InteropIdentifierRepository;
import org.apache.fineract.interoperation.serialization.InteropDataValidator;
import org.apache.fineract.organisation.monetary.domain.ApplicationCurrencyRepository;
import org.apache.fineract.portfolio.loanaccount.data.LoanAccountData;
import org.apache.fineract.portfolio.loanaccount.domain.LoanRepositoryWrapper;
import org.apache.fineract.portfolio.note.domain.NoteRepository;
import org.apache.fineract.portfolio.paymenttype.domain.PaymentType;
import org.apache.fineract.portfolio.paymenttype.domain.PaymentTypeRepository;
import org.apache.fineract.portfolio.savings.domain.SavingsAccountRepository;
import org.apache.fineract.portfolio.savings.domain.SavingsAccountTransactionRepository;
import org.apache.fineract.portfolio.savings.domain.SavingsAccountTransactionSummaryWrapper;
import org.apache.fineract.portfolio.savings.domain.SavingsHelper;
import org.apache.fineract.portfolio.savings.service.SavingsAccountDomainService;
import org.apache.fineract.useradministration.domain.PermissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class EdgeRegressionbd8e6b31e1e8Test {

    private static final String INTEROP_PAYMENT_TYPE = "interop-payment-type";

    @Mock
    private PlatformSecurityContext securityContext;
    @Mock
    private InteropDataValidator dataValidator;
    @Mock
    private SavingsAccountRepository savingsAccountRepository;
    @Mock
    private SavingsAccountTransactionRepository savingsAccountTransactionRepository;
    @Mock
    private ApplicationCurrencyRepository currencyRepository;
    @Mock
    private NoteRepository noteRepository;
    @Mock
    private PaymentTypeRepository paymentTypeRepository;
    @Mock
    private InteropIdentifierRepository identifierRepository;
    @Mock
    private LoanRepositoryWrapper loanRepositoryWrapper;
    @Mock
    private SavingsHelper savingsHelper;
    @Mock
    private SavingsAccountTransactionSummaryWrapper savingsAccountTransactionSummaryWrapper;
    @Mock
    private SavingsAccountDomainService savingsAccountService;
    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private PortfolioCommandSourceWritePlatformService commandsSourceWritePlatformService;
    @Mock
    private DefaultToApiJsonSerializer<LoanAccountData> toApiJsonSerializer;
    @Mock
    private DatabaseSpecificSQLGenerator sqlGenerator;

    @Mock
    private PermissionRepository permissionRepository;
    @Mock
    private GlobalConfigurationRepositoryWrapper globalConfigurationRepository;
    @Mock
    private CacheManager cacheManager;

    @InjectMocks
    private InteropServiceImpl interopService;

    @Test
    void findPaymentTypeShouldReturnConfiguredNonCashPaymentTypeInsteadOfFirstNonCash() {
        ConfigurationDomainService configurationDomainService = new ConfigurationDomainServiceJpa(permissionRepository,
                globalConfigurationRepository, null);
        this.interopService = new InteropServiceImpl(securityContext, dataValidator, savingsAccountRepository,
                savingsAccountTransactionRepository, currencyRepository, noteRepository, paymentTypeRepository, identifierRepository,
                loanRepositoryWrapper, savingsHelper, savingsAccountTransactionSummaryWrapper, savingsAccountService,
                configurationDomainService, jdbcTemplate, commandsSourceWritePlatformService, toApiJsonSerializer, sqlGenerator);

        PaymentType firstNonCash = new PaymentType("First non-cash", "first", false, 1L, "FIRST", false);
        PaymentType configuredNonCash = new PaymentType("Configured type", "configured", false, 2L, "CONFIGURED", false);
        PaymentType cash = new PaymentType("Cash", "cash", true, 3L, "CASH", false);

        GlobalConfigurationPropertyData property = new GlobalConfigurationPropertyData().setName(INTEROP_PAYMENT_TYPE)
                .setStringValue("Configured type");

        when(globalConfigurationRepository.findOneByNameWithNotFoundDetection(INTEROP_PAYMENT_TYPE)).thenReturn(property);
        when(paymentTypeRepository.findAll()).thenReturn(List.of(firstNonCash, configuredNonCash, cash));

        PaymentType result = interopService.findPaymentType();

        assertSame(configuredNonCash, result);
    }

    @Test
    void findPaymentTypeShouldFailClearlyWhenInteropPaymentTypeConfigurationIsMissing() {
        ConfigurationDomainService configurationDomainService = new ConfigurationDomainServiceJpa(permissionRepository,
                globalConfigurationRepository, null);
        this.interopService = new InteropServiceImpl(securityContext, dataValidator, savingsAccountRepository,
                savingsAccountTransactionRepository, currencyRepository, noteRepository, paymentTypeRepository, identifierRepository,
                loanRepositoryWrapper, savingsHelper, savingsAccountTransactionSummaryWrapper, savingsAccountService,
                configurationDomainService, jdbcTemplate, commandsSourceWritePlatformService, toApiJsonSerializer, sqlGenerator);

        when(globalConfigurationRepository.findOneByNameWithNotFoundDetection(INTEROP_PAYMENT_TYPE))
                .thenThrow(new GlobalConfigurationPropertyNotFoundException(INTEROP_PAYMENT_TYPE));

        assertThrows(GlobalConfigurationPropertyNotFoundException.class, () -> interopService.findPaymentType());
    }
}
