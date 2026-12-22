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
package org.apache.fineract.portfolio.collectionsheet.service;

import java.util.Collections;
import java.util.List;
import org.apache.fineract.infrastructure.core.api.JsonCommand;
import org.apache.fineract.infrastructure.core.service.TransactionBoundApplicationEventPublisher;
import org.apache.fineract.portfolio.collectionsheet.data.CollectionSheetTransactionDataValidator;
import org.apache.fineract.portfolio.collectionsheet.serialization.CollectionSheetBulkDisbursalCommandFromApiJsonDeserializer;
import org.apache.fineract.portfolio.collectionsheet.serialization.CollectionSheetBulkRepaymentCommandFromApiJsonDeserializer;
import org.apache.fineract.portfolio.loanaccount.service.LoanWritePlatformService;
import org.apache.fineract.portfolio.paymentdetail.domain.PaymentDetail;
import org.apache.fineract.portfolio.paymentdetail.service.PaymentDetailWritePlatformService;
import org.apache.fineract.portfolio.savings.data.SavingsAccountTransactionDTO;
import org.apache.fineract.portfolio.savings.domain.DepositAccountAssembler;
import org.apache.fineract.portfolio.savings.domain.SavingsAccountTransaction;
import org.apache.fineract.portfolio.savings.service.DepositAccountWritePlatformService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class EdgeRegressiona2ed13bc5ec2Test {

    @Mock
    private LoanWritePlatformService loanWritePlatformService;
    @Mock
    private CollectionSheetBulkRepaymentCommandFromApiJsonDeserializer bulkRepaymentCommandFromApiJsonDeserializer;
    @Mock
    private CollectionSheetBulkDisbursalCommandFromApiJsonDeserializer bulkDisbursalCommandFromApiJsonDeserializer;
    @Mock
    private CollectionSheetTransactionDataValidator transactionDataValidator;
    @Mock
    private DepositAccountAssembler accountAssembler;
    @Mock
    private DepositAccountWritePlatformService accountWritePlatformService;
    @Mock
    private PaymentDetailWritePlatformService paymentDetailWritePlatformService;
    @Mock
    private TransactionBoundApplicationEventPublisher eventPublisher;

    @InjectMocks
    private CollectionSheetWritePlatformServiceJpaRepositoryImpl underTest;

    @Test
    public void testUpdateCollectionSheetShouldThrowExceptionWhenMandatorySavingsDepositFails() {
        // given
        final JsonCommand command = Mockito.mock(JsonCommand.class);
        final PaymentDetail paymentDetail = Mockito.mock(PaymentDetail.class);
        final SavingsAccountTransactionDTO savingsAccountTransactionDTO = Mockito.mock(SavingsAccountTransactionDTO.class);
        final SavingsAccountTransaction savingsAccountTransaction = Mockito.mock(SavingsAccountTransaction.class);

        Mockito.when(command.stringValueOfParameterNamed("note")).thenReturn(null);
        Mockito.when(paymentDetailWritePlatformService.createAndPersistPaymentDetail(Mockito.any(), Mockito.any())).thenReturn(paymentDetail);
        
        // Mocking bulk repayments and disbursals to return empty maps to avoid deep nesting issues
        Mockito.when(bulkRepaymentCommandFromApiJsonDeserializer.commandFromApiJson(Mockito.any(), Mockito.any())).thenReturn(Mockito.mock(org.apache.fineract.portfolio.collectionsheet.command.CollectionSheetBulkRepaymentCommand.class));
        Mockito.when(loanWritePlatformService.makeLoanBulkRepayment(Mockito.any())).thenReturn(Collections.emptyMap());
        Mockito.when(bulkDisbursalCommandFromApiJsonDeserializer.commandFromApiJson(Mockito.any())).thenReturn(Mockito.mock(org.apache.fineract.portfolio.collectionsheet.command.CollectionSheetBulkDisbursalCommand.class));
        Mockito.when(loanWritePlatformService.bulkLoanDisbursal(Mockito.any(), Mockito.any(), Mockito.anyBoolean())).thenReturn(Collections.emptyMap());

        // Setup mandatory savings transactions
        Mockito.when(accountAssembler.assembleBulkMandatorySavingsAccountTransactionDTOs(Mockito.any(), Mockito.any())).thenReturn(List.of(savingsAccountTransactionDTO));

        // The bug: this exception is caught and swallowed in the loop
        Mockito.when(accountWritePlatformService.mandatorySavingsAccountDeposit(savingsAccountTransactionDTO))
                .thenThrow(new RuntimeException("Mandatory savings deposit failed"));

        // when & then
        // If the bug is present, the exception is swallowed and the method returns a result instead of throwing.
        // If the bug is fixed, the exception should propagate up.
        Assertions.assertThrows(RuntimeException.class, () -> underTest.updateCollectionSheet(command));
    }
}