/*
 * Axelor Business Solutions
 *
 * Copyright (C) 2005-2026 Axelor (<http://axelor.com>).
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.axelor.apps.account.service.loan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.axelor.apps.account.db.Loan;
import com.axelor.apps.account.db.LoanLine;
import com.axelor.apps.account.db.repo.LoanLineRepository;
import com.axelor.apps.account.db.repo.LoanRepository;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Currency;
import com.axelor.apps.base.service.CurrencyScaleService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoanAdjustmentServiceImplTest {

  private LoanAdjustmentServiceImpl service;
  private CurrencyScaleService scale;

  @BeforeEach
  void setUp() {
    scale = mock(CurrencyScaleService.class);
    when(scale.getCurrencyScale(nullable(Currency.class))).thenReturn(2);
    when(scale.getScaledValue(any(BigDecimal.class), anyInt()))
        .thenAnswer(i -> ((BigDecimal) i.getArgument(0)).setScale(2, RoundingMode.HALF_UP));
    service =
        new LoanAdjustmentServiceImpl(
            new LoanLineComputationServiceImpl(scale), mock(LoanRepository.class), scale);
  }

  private Loan scheduledLoan() throws AxelorException {
    Loan loan = new Loan();
    loan.setReference("EMP0001");
    loan.setCompany(new Company());
    loan.setCurrency(new Currency());
    loan.setAmount(new BigDecimal("100000"));
    loan.setAnnualInterestRate(new BigDecimal("3.6"));
    loan.setDurationInMonth(12);
    loan.setMonthlyInsuranceAmount(new BigDecimal("50"));
    loan.setFirstInstallmentDate(LocalDate.of(2026, 2, 1));
    loan.setComputationModeSelect(LoanRepository.COMPUTATION_MODE_CONSTANT_PAYMENT);
    loan.setStatusSelect(LoanRepository.STATUS_ONGOING);
    List<LoanLine> lines = new LoanLineComputationServiceImpl(scale).computeLines(loan);
    lines.forEach(line -> line.setLoan(loan));
    loan.setLineList(new ArrayList<>(lines));
    return loan;
  }

  private LoanLine line(Loan loan, int index) {
    return loan.getLineList().get(index);
  }

  private List<LoanLine> sorted(Loan loan) {
    List<LoanLine> lines = new ArrayList<>(loan.getLineList());
    lines.sort(Comparator.comparing(LoanLine::getInstallmentDate));
    return lines;
  }

  private LoanLine lastLine(Loan loan) {
    List<LoanLine> lines = sorted(loan);
    return lines.get(lines.size() - 1);
  }

  private boolean isZero(BigDecimal value) {
    return BigDecimal.ZERO.compareTo(value) == 0;
  }

  @Test
  void computeEditedLine_interest_keepsTotalAdjustsCapitalAndRemainingDebt()
      throws AxelorException {
    Loan loan = scheduledLoan();
    LoanLine first = line(loan, 0); // interest 300, capital 8196.73, insurance 50, total 8546.73
    first.setInterestAmount(new BigDecimal("400.00"));
    first.setEditedFieldSelect(LoanLineRepository.EDITED_FIELD_INTEREST);

    service.computeEditedLine(first);

    // total kept ; capital = 8546.73 - 400 - 50 ; remainingDebtAfter = 100000 - 8096.73
    assertEquals(0, new BigDecimal("8546.73").compareTo(first.getTotalAmount()));
    assertEquals(0, new BigDecimal("8096.73").compareTo(first.getCapitalAmount()));
    assertEquals(0, new BigDecimal("91903.27").compareTo(first.getRemainingDebtAfter()));
    assertTrue(Boolean.TRUE.equals(first.getIsManuallyModified()));
  }

  @Test
  void computeEditedLine_capital_recomputesTotal() throws AxelorException {
    Loan loan = scheduledLoan();
    LoanLine first = line(loan, 0);
    first.setCapitalAmount(new BigDecimal("9000.00"));
    first.setEditedFieldSelect(LoanLineRepository.EDITED_FIELD_CAPITAL);

    service.computeEditedLine(first);

    assertEquals(0, new BigDecimal("9350.00").compareTo(first.getTotalAmount()));
    assertEquals(0, new BigDecimal("91000.00").compareTo(first.getRemainingDebtAfter()));
  }

  @Test
  void recomputeSchedule_capitalEdit_reamortizesFollowingToZero() throws AxelorException {
    Loan loan = scheduledLoan();
    LoanLine edited = line(loan, 1);
    edited.setCapitalAmount(new BigDecimal("10000.00"));
    edited.setEditedFieldSelect(LoanLineRepository.EDITED_FIELD_CAPITAL);
    service.computeEditedLine(edited);

    service.recomputeSchedule(loan);

    assertEquals(12, loan.getLineList().size());
    assertTrue(isZero(lastLine(loan).getRemainingDebtAfter()));
  }

  @Test
  void recomputeSchedule_insuranceEdit_carriesInsuranceForward() throws AxelorException {
    Loan loan = scheduledLoan();
    LoanLine edited = line(loan, 0);
    edited.setInsuranceAmount(new BigDecimal("80.00"));
    edited.setEditedFieldSelect(LoanLineRepository.EDITED_FIELD_INSURANCE);
    service.computeEditedLine(edited);

    List<LoanLine> result = service.recomputeSchedule(loan);

    assertTrue(
        result.stream()
            .allMatch(l -> new BigDecimal("80.00").compareTo(l.getInsuranceAmount()) == 0));
    assertTrue(isZero(lastLine(loan).getRemainingDebtAfter()));
  }

  @Test
  void defer_capitalizeAndRecompute_extendsScheduleAndReachesZero() throws AxelorException {
    Loan loan = scheduledLoan();

    service.defer(loan, 2, true, true, true);

    List<LoanLine> lines = sorted(loan);
    assertEquals(14, lines.size());
    assertTrue(isZero(lines.get(0).getCapitalAmount()));
    assertTrue(isZero(lines.get(1).getCapitalAmount()));
    // remaining debt grows over the two deferred months (interest capitalized)
    assertTrue(lines.get(1).getRemainingDebtAfter().compareTo(new BigDecimal("100000")) > 0);
    assertTrue(isZero(lastLine(loan).getRemainingDebtAfter()));
    assertTrue(loan.getScheduleSnapshot() != null);
  }

  @Test
  void defer_withoutCapitalize_keepsExistingLinesShiftsDatesAndAddsDeferredMonths()
      throws AxelorException {
    Loan loan = scheduledLoan();
    // Manually edit an installment; it must survive the deferral untouched.
    LoanLine edited = line(loan, 5);
    edited.setCapitalAmount(new BigDecimal("1234.56"));
    BigDecimal editedCapital = edited.getCapitalAmount();

    service.defer(loan, 2, false, false, true);

    List<LoanLine> lines = sorted(loan);
    // 12 original installments kept + 2 deferred = 14
    assertEquals(14, lines.size());
    // The two earliest are the interest-only deferred months.
    assertTrue(isZero(lines.get(0).getCapitalAmount()));
    assertEquals(0, new BigDecimal("300.00").compareTo(lines.get(0).getInterestAmount()));
    assertEquals(0, new BigDecimal("100000").compareTo(lines.get(0).getRemainingDebtAfter()));
    // The manually edited line is preserved.
    assertEquals(0, editedCapital.compareTo(edited.getCapitalAmount()));
    assertTrue(loan.getLineList().contains(edited));
  }

  @Test
  void cancelDeferral_removesDeferralInstallmentsRestoresDatesAndKeepsAmounts()
      throws AxelorException {
    Loan loan = scheduledLoan();
    // The first installment is already booked and must be preserved.
    line(loan, 0).setAccountMove(new com.axelor.apps.account.db.Move());
    LoanLine tracked = line(loan, 3); // a planned installment
    LocalDate originalDate = tracked.getInstallmentDate();
    BigDecimal originalCapital = tracked.getCapitalAmount();
    service.defer(loan, 2, false, false, true);
    assertEquals(14, loan.getLineList().size());

    service.cancelDeferral(loan);

    // deferral installments removed -> back to 12
    assertEquals(12, loan.getLineList().size());
    assertNotNull(line(loan, 0).getAccountMove()); // booked line kept
    // the other installments keep their amount and get their original date back
    assertEquals(originalDate, tracked.getInstallmentDate());
    assertEquals(0, originalCapital.compareTo(tracked.getCapitalAmount()));
    assertNull(loan.getScheduleSnapshot());
  }

  @Test
  void cancelDeferral_capitalizeAndRecompute_restoresScheduleBeforeDeferral()
      throws AxelorException {
    Loan loan = scheduledLoan();
    List<LoanLine> originalLines = sorted(loan);
    service.defer(loan, 2, true, true, true);

    service.cancelDeferral(loan);

    List<LoanLine> lines = sorted(loan);
    assertEquals(12, lines.size());
    for (int i = 0; i < lines.size(); i++) {
      LoanLine original = originalLines.get(i);
      LoanLine restored = lines.get(i);
      assertEquals(original.getInstallmentDate(), restored.getInstallmentDate());
      assertEquals(
          0, original.getRemainingDebtBefore().compareTo(restored.getRemainingDebtBefore()));
      assertEquals(0, original.getCapitalAmount().compareTo(restored.getCapitalAmount()));
      assertEquals(0, original.getTotalAmount().compareTo(restored.getTotalAmount()));
    }
    assertEquals(
        0,
        new BigDecimal("100000")
            .compareTo(
                lines.stream()
                    .map(LoanLine::getCapitalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)));
    assertNull(loan.getScheduleSnapshot());
  }

  @Test
  void cancelDeferral_bookedDeferralInstallment_resumesFromBookedRemainingDebt()
      throws AxelorException {
    Loan loan = scheduledLoan();
    service.defer(loan, 2, true, true, true);
    LoanLine bookedDeferralLine = sorted(loan).get(0);
    bookedDeferralLine.setAccountMove(new com.axelor.apps.account.db.Move());
    BigDecimal bookedRemainingDebtAfter = bookedDeferralLine.getRemainingDebtAfter();

    service.cancelDeferral(loan);

    List<LoanLine> lines = sorted(loan);
    assertEquals(13, lines.size());
    assertEquals(bookedDeferralLine, lines.get(0));
    assertEquals(0, bookedRemainingDebtAfter.compareTo(bookedDeferralLine.getRemainingDebtAfter()));
    for (int i = 1; i < lines.size(); i++) {
      assertEquals(
          0,
          lines
              .get(i - 1)
              .getRemainingDebtAfter()
              .compareTo(lines.get(i).getRemainingDebtBefore()));
      assertEquals(
          lines.get(i - 1).getInstallmentDate().plusMonths(1), lines.get(i).getInstallmentDate());
    }
    assertTrue(isZero(lastLine(loan).getRemainingDebtAfter()));
    assertNull(loan.getScheduleSnapshot());
  }

  @Test
  void defer_capitalizeWithoutRecompute_followingInstallmentsRepayCapitalizedInterest()
      throws AxelorException {
    Loan loan = new Loan();
    loan.setCurrency(new Currency());
    loan.setAmount(new BigDecimal("12000"));
    loan.setAnnualInterestRate(new BigDecimal("6"));
    loan.setDurationInMonth(12);
    loan.setFirstInstallmentDate(LocalDate.of(2026, 11, 15));
    loan.setComputationModeSelect(LoanRepository.COMPUTATION_MODE_CONSTANT_PAYMENT);
    List<LoanLine> initialLines = new LoanLineComputationServiceImpl(scale).computeLines(loan);
    loan.setLineList(new ArrayList<>(initialLines));
    BigDecimal installmentTotal = initialLines.get(0).getTotalAmount();

    service.defer(loan, 1, true, false, false);

    List<LoanLine> lines = sorted(loan);
    assertEquals(13, lines.size());
    assertEquals(0, new BigDecimal("12060.00").compareTo(lines.get(0).getRemainingDebtAfter()));
    assertEquals(0, new BigDecimal("12060.00").compareTo(lines.get(1).getRemainingDebtBefore()));
    assertEquals(0, new BigDecimal("60.30").compareTo(lines.get(1).getInterestAmount()));
    for (int i = 1; i < lines.size(); i++) {
      assertEquals(
          0,
          lines
              .get(i - 1)
              .getRemainingDebtAfter()
              .compareTo(lines.get(i).getRemainingDebtBefore()));
      if (i < lines.size() - 1) {
        assertEquals(0, installmentTotal.compareTo(lines.get(i).getTotalAmount()));
      }
    }
    assertEquals(
        0,
        new BigDecimal("12060.00")
            .compareTo(
                lines.stream()
                    .map(LoanLine::getCapitalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)));
    assertTrue(isZero(lastLine(loan).getRemainingDebtAfter()));
  }
}
