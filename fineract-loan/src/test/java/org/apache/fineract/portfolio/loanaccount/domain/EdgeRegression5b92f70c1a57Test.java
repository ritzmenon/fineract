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
package org.apache.fineract.portfolio.loanaccount.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import org.apache.fineract.organisation.monetary.domain.MonetaryCurrency;
import org.apache.fineract.organisation.monetary.domain.Money;
import org.apache.fineract.organisation.monetary.domain.MoneyHelper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class EdgeRegression5b92f70c1a57Test {

    private static final MonetaryCurrency CURRENCY = new MonetaryCurrency("USD", 2, null);
    private static final LocalDate FROM_DATE = LocalDate.of(2023, 1, 1);
    private static final LocalDate DUE_DATE = LocalDate.of(2023, 1, 29); // 28 days in installment
    private static final LocalDate ELAPSED_DATE = LocalDate.of(2023, 1, 15); // 14 days elapsed

    private static MockedStatic<MoneyHelper> moneyHelperMock;

    @BeforeAll
    static void setUpStatics() {
        moneyHelperMock = mockStatic(MoneyHelper.class);
        // The ticket mentions HALF_EVEN rounding
        moneyHelperMock.when(MoneyHelper::getRoundingMode).thenReturn(RoundingMode.HALF_EVEN);
        // Using a standard MathContext as used in the code
        moneyHelperMock.when(MoneyHelper::getMathContext).thenReturn(new MathContext(19, RoundingMode.HALF_EVEN));
    }

    @AfterAll
    static void tearDownStatics() {
        moneyHelperMock.close();
    }

    @Test
    void getInterestChargedProratedTill_ShouldReturnCorrectAmountForHalfEvenRounding() {
        // Interest 10.21, 28-day installment, 14 days elapsed.
        // Exact value: (10.21 / 28) * 14 = 5.105
        // 5.105 rounded HALF_EVEN should be 5.10
        // The bug causes it to return 5.11 due to intermediate precision loss

        Loan loan = mock(Loan.class);
        LoanRepaymentScheduleInstallment installment = new LoanRepaymentScheduleInstallment(loan);
        
        installment.setFromDate(FROM_DATE);
        installment.setDueDate(DUE_DATE);
        
        BigDecimal interestAmount = new BigDecimal("10.21");
        Money interestMoney = Money.of(CURRENCY, interestAmount);

        // We need to mock the behavior of getInterestCharged(currency) and getInterestOutstanding(currency)
        // Since we can't easily mock the internal calls of the object under test if they are not final/overridable,
        // and the class is a domain entity, we rely on the fact that we can set the fields if they were accessible.
        // However, the fields are private. But the class has a constructor that sets them.
        // The constructor provided in the file is:
        // public LoanRepaymentScheduleInstallment(final Loan loan, final Integer installmentNumber, final LocalDate fromDate, 
        // final LocalDate dueDate, final BigDecimal principal, final BigDecimal interest, final BigDecimal feeCharges, 
        // final BigDecimal penaltyCharges, final BigDecimal creditedPrincipal, final BigDecimal creditedInterest, 
        // final BigDecimal creditedFee, final BigDecimal creditedPenalty, boolean additional, boolean isDownPayment, boolean isReAged)

        LoanRepaymentScheduleInstallment installmentWithInterest = new LoanRepaymentScheduleInstallment(
                loan,
                1,
                FROM_DATE,
                DUE_DATE,
                BigDecimal.ZERO,
                interestAmount,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                false,
                false,
                true
        );

        // We need to ensure getInterestOutstanding(currency) returns 0 so that interestSettled is 10.21
        // and the comparison 'prorated.isGreaterThan(interestSettled) ? prorated : interestSettled' doesn't interfere.
        // Since we can't mock the method on the same object easily without spy, let's use a spy.
        
        // Actually, the class uses getInterestCharged(currency) and getInterestOutstanding(currency).
        // Looking at the provided code, these methods are not shown in full but they are part of the class.
        // In a real scenario, getInterestCharged(currency) likely returns Money.of(currency, this.interest).
        // Let's assume the fields are set correctly via constructor.
        
        // To handle getInterestOutstanding(currency) returning 0, we can't easily if it's a real method.
        // But if we assume it's a standard implementation: 
        // getInterestOutstanding(currency) = getInterestCharged(currency) - getInterestPaid(currency).
        // If we don't set any paid amount, outstanding == charged.
        // If outstanding == charged, then interestSettled = charged - outstanding = 0.
        // Then the method returns prorated (if prorated > 0).

        Money result = installmentWithInterest.getInterestChargedProratedTill(ELAPSED_DATE, CURRENCY);

        // Expected: 5.10
        // Buggy result: 5.11
        assertThat(result.getAmount()).isEqualByComparingTo(new BigDecimal("5.10"));
    }
}