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

import com.axelor.apps.account.db.Loan;
import com.axelor.apps.account.db.LoanLine;
import com.axelor.apps.account.db.repo.LoanLineRepository;
import com.axelor.apps.account.db.repo.LoanRepository;
import com.axelor.apps.account.exception.AccountExceptionMessage;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.CurrencyScaleService;
import com.axelor.i18n.I18n;
import com.google.inject.persist.Transactional;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class LoanAdjustmentServiceImpl implements LoanAdjustmentService {

  protected static final MathContext MC = MathContext.DECIMAL64;
  protected static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
  protected static final BigDecimal TWELVE = BigDecimal.valueOf(12);
  protected static final String SNAPSHOT_LINE_SEPARATOR = "\n";
  protected static final String SNAPSHOT_FIELD_SEPARATOR = ";";

  protected LoanLineComputationService loanLineComputationService;
  protected LoanRepository loanRepository;
  protected CurrencyScaleService currencyScaleService;

  @Inject
  public LoanAdjustmentServiceImpl(
      LoanLineComputationService loanLineComputationService,
      LoanRepository loanRepository,
      CurrencyScaleService currencyScaleService) {
    this.loanLineComputationService = loanLineComputationService;
    this.loanRepository = loanRepository;
    this.currencyScaleService = currencyScaleService;
  }

  @Override
  public LoanLine getNextUnpaidLine(Loan loan) {
    return orderedPlannedLines(loan).stream().findFirst().orElse(null);
  }

  @Override
  public void computeEditedLine(LoanLine loanLine) throws AxelorException {
    Loan loan = loanLine.getLoan();
    BigDecimal rdBefore = nz(loanLine.getRemainingDebtBefore());
    BigDecimal interest = nz(loanLine.getInterestAmount());
    BigDecimal capital = nz(loanLine.getCapitalAmount());
    BigDecimal insurance = nz(loanLine.getInsuranceAmount());
    BigDecimal total = nz(loanLine.getTotalAmount());

    checkAmountsNotNegative(interest, capital, insurance);

    if (nz(loanLine.getEditedFieldSelect()) == LoanLineRepository.EDITED_FIELD_INTEREST) {
      // Keep the installment total and adjust the capital repayment.
      capital = scale(loan, total.subtract(interest).subtract(insurance));
      if (capital.signum() < 0) {
        capital = BigDecimal.ZERO;
      }
    }

    checkCapitalWithinRemainingDebt(capital, rdBefore);

    loanLine.setCapitalAmount(capital);
    loanLine.setTotalAmount(scale(loan, interest.add(capital).add(insurance)));
    loanLine.setRemainingDebtAfter(scale(loan, rdBefore.subtract(capital)));
    loanLine.setIsManuallyModified(true);
  }

  @Override
  public void checkBeforeSave(LoanLine loanLine) throws AxelorException {
    if (loanLine.getAccountMove() != null) {
      // A booked installment is read-only: it is not checked again.
      return;
    }
    BigDecimal capital = nz(loanLine.getCapitalAmount());
    checkAmountsNotNegative(
        nz(loanLine.getInterestAmount()), capital, nz(loanLine.getInsuranceAmount()));
    checkCapitalWithinRemainingDebt(capital, nz(loanLine.getRemainingDebtBefore()));
  }

  protected void checkAmountsNotNegative(
      BigDecimal interest, BigDecimal capital, BigDecimal insurance) throws AxelorException {
    if (interest.signum() < 0 || capital.signum() < 0 || insurance.signum() < 0) {
      throw new AxelorException(
          LoanLine.class,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.LOAN_LINE_NEGATIVE_AMOUNT));
    }
  }

  protected void checkCapitalWithinRemainingDebt(BigDecimal capital, BigDecimal remainingDebtBefore)
      throws AxelorException {
    if (capital.compareTo(remainingDebtBefore) > 0) {
      throw new AxelorException(
          LoanLine.class,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.LOAN_LINE_CAPITAL_EXCEEDS_REMAINING_DEBT));
    }
  }

  @Override
  public List<LoanLine> recomputeSchedule(Loan loan) throws AxelorException {
    List<LoanLine> planned = orderedPlannedLines(loan);
    LoanLine anchor =
        planned.stream()
            .filter(line -> nz(line.getEditedFieldSelect()) != 0)
            .findFirst()
            .orElse(null);
    if (anchor == null) {
      return orderedLines(loan);
    }
    int field = nz(anchor.getEditedFieldSelect());
    int anchorIndex = planned.indexOf(anchor);
    List<LoanLine> after = planned.subList(anchorIndex + 1, planned.size());

    switch (field) {
      case LoanLineRepository.EDITED_FIELD_CAPITAL:
        List<LoanLine> tail =
            loanLineComputationService.computeLinesFrom(
                loan,
                anchor.getRemainingDebtAfter(),
                anchor.getInstallmentDate().plusMonths(1),
                after.size());
        replaceLines(loan, after, tail);
        break;
      case LoanLineRepository.EDITED_FIELD_INSURANCE:
        carryInsurance(loan, anchor.getInsuranceAmount(), after);
        break;
      case LoanLineRepository.EDITED_FIELD_INTEREST:
      default:
        regularizeOnLastLine(loan, planned.subList(anchorIndex, planned.size()));
        break;
    }

    planned.forEach(line -> line.setEditedFieldSelect(LoanLineRepository.EDITED_FIELD_NONE));
    return orderedLines(loan);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void defer(
      Loan loan,
      int installmentCount,
      boolean capitalizeInterest,
      boolean recomputePayment,
      boolean keepInsurance)
      throws AxelorException {
    List<LoanLine> planned = orderedPlannedLines(loan);
    if (planned.isEmpty() || installmentCount <= 0) {
      throw new AxelorException(
          Loan.class,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.LOAN_NO_INSTALLMENT_TO_ADJUST));
    }
    takeSnapshot(loan);
    applyDeferral(
        loan,
        planned,
        installmentCount,
        capitalizeInterest,
        recomputePayment,
        keepInsurance,
        false);
    loanRepository.save(loan);
  }

  @Override
  public void applyParameterizedDeferral(Loan loan) throws AxelorException {
    int installmentCount = nz(loan.getDeferralInstallmentCount());
    List<LoanLine> planned = orderedPlannedLines(loan);
    if (installmentCount <= 0 || planned.isEmpty()) {
      return;
    }
    applyDeferral(
        loan,
        planned,
        installmentCount,
        Boolean.TRUE.equals(loan.getDeferralCapitalizeInterest()),
        Boolean.TRUE.equals(loan.getDeferralRecomputePayment()),
        Boolean.TRUE.equals(loan.getDeferralKeepInsurance()),
        true);
  }

  /**
   * Builds the deferral installments and grafts them at the head of the given planned schedule,
   * shifting or recomputing the following installments. Callers own the snapshot policy and the
   * persistence. When {@code draftDeferral} is true the created installments are flagged as a
   * deferral negociated during the setting phase, so a later repayment-phase cancellation leaves
   * them untouched.
   */
  protected void applyDeferral(
      Loan loan,
      List<LoanLine> planned,
      int installmentCount,
      boolean capitalizeInterest,
      boolean recomputePayment,
      boolean keepInsurance,
      boolean draftDeferral)
      throws AxelorException {
    LoanLine first = planned.get(0);
    LocalDate startDate = first.getInstallmentDate();
    BigDecimal rd = first.getRemainingDebtBefore();
    BigDecimal t = monthlyRate(loan);
    BigDecimal insurance = keepInsurance ? insuranceOf(loan) : BigDecimal.ZERO;
    int resumeCount = planned.size();

    List<LoanLine> deferralLines = new ArrayList<>();
    for (int j = 0; j < installmentCount; j++) {
      BigDecimal interest = scale(loan, rd.multiply(t));
      LoanLine line = new LoanLine();
      line.setInstallmentDate(startDate.plusMonths(j));
      line.setRemainingDebtBefore(rd);
      line.setInsuranceAmount(insurance);
      line.setCapitalAmount(BigDecimal.ZERO);
      line.setIsManuallyModified(true);
      line.setIsDeferral(true);
      line.setIsDraftDeferral(draftDeferral);
      if (capitalizeInterest) {
        line.setInterestAmount(BigDecimal.ZERO);
        rd = scale(loan, rd.add(interest));
        line.setTotalAmount(insurance);
      } else {
        line.setInterestAmount(interest);
        line.setTotalAmount(scale(loan, interest.add(insurance)));
      }
      line.setRemainingDebtAfter(rd);
      deferralLines.add(line);
    }

    if (capitalizeInterest && recomputePayment) {
      // Recompute the following installments on the new (higher) remaining debt.
      LocalDate resumeDate = startDate.plusMonths(installmentCount);
      List<LoanLine> resumed =
          loanLineComputationService.computeLinesFrom(loan, rd, resumeDate, resumeCount);
      removePlannedLines(loan);
      resumed.forEach(loan::addLineListItem);
    } else {
      // Keep the existing installments (including manual edits): only shift their dates.
      for (LoanLine plannedLine : planned) {
        plannedLine.setInstallmentDate(
            plannedLine.getInstallmentDate().plusMonths(installmentCount));
      }
      if (capitalizeInterest) {
        rebaseKeepingInstallmentTotals(loan, planned, rd, t);
      }
    }
    deferralLines.forEach(loan::addLineListItem);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void cancelDeferral(Loan loan) throws AxelorException {
    if (loan.getScheduleSnapshot() == null || loan.getScheduleSnapshot().isBlank()) {
      throw new AxelorException(
          Loan.class,
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(AccountExceptionMessage.LOAN_NO_ADJUSTMENT_TO_CANCEL));
    }
    // Remove the (planned) deferral installments and shift the other installments back, without
    // resetting their amounts (manual edits are preserved). Booked installments are out of scope.
    // Deferral installments negociated during the setting phase (draft "différé") are kept: they
    // are
    // baked into the schedule and cannot be cancelled once the loan is validated.
    long deferralCount =
        loan.getLineList().stream().filter(this::isCancellableDeferralLine).count();
    loan.getLineList().removeIf(this::isCancellableDeferralLine);

    if (deferralCount > 0) {
      for (LoanLine line : orderedPlannedLines(loan)) {
        line.setInstallmentDate(line.getInstallmentDate().minusMonths(deferralCount));
      }
    }
    // A deferral with capitalized interest and recomputed payments rebuilt the following
    // installments on a higher remaining debt: shifting them back is not enough, the schedule
    // saved before the deferral is restored.
    List<LoanLine> snapshotLines = deserializeSnapshot(loan.getScheduleSnapshot());
    if (isScheduleRebuiltByDeferral(loan, snapshotLines)) {
      removePlannedLines(loan);
      snapshotLines.forEach(loan::addLineListItem);
    } else {
      rebuildPlannedLinesFromLastBookedLine(loan);
    }
    loan.setScheduleSnapshot(null);
    loanRepository.save(loan);
  }

  /**
   * A planned, repayment-phase deferral installment (not a draft "différé"), removable on cancel.
   */
  protected boolean isCancellableDeferralLine(LoanLine line) {
    return Boolean.TRUE.equals(line.getIsDeferral())
        && !Boolean.TRUE.equals(line.getIsDraftDeferral())
        && line.getAccountMove() == null;
  }

  /** Re-amortizes keeping each installment capital fixed; the last installment reaches zero. */
  protected void regularizeOnLastLine(Loan loan, List<LoanLine> lines) {
    for (int i = 1; i < lines.size(); i++) {
      LoanLine line = lines.get(i);
      BigDecimal rdBefore = lines.get(i - 1).getRemainingDebtAfter();
      line.setRemainingDebtBefore(rdBefore);
      BigDecimal capital = (i == lines.size() - 1) ? rdBefore : nz(line.getCapitalAmount());
      line.setCapitalAmount(capital);
      line.setRemainingDebtAfter(scale(loan, rdBefore.subtract(capital)));
      line.setTotalAmount(
          scale(
              loan, nz(line.getInterestAmount()).add(capital).add(nz(line.getInsuranceAmount()))));
    }
  }

  protected void carryInsurance(Loan loan, BigDecimal insurance, List<LoanLine> lines) {
    for (LoanLine line : lines) {
      line.setInsuranceAmount(insurance);
      line.setTotalAmount(
          scale(
              loan,
              nz(line.getInterestAmount()).add(nz(line.getCapitalAmount())).add(nz(insurance))));
    }
  }

  protected void replaceLines(Loan loan, List<LoanLine> toRemove, List<LoanLine> toAdd) {
    List<LoanLine> removable = new ArrayList<>(toRemove);
    loan.getLineList().removeAll(removable);
    toAdd.forEach(loan::addLineListItem);
  }

  protected void removePlannedLines(Loan loan) {
    if (loan.getLineList() != null) {
      loan.getLineList().removeIf(line -> line.getAccountMove() == null);
    }
  }

  protected List<LoanLine> orderedLines(Loan loan) {
    if (loan.getLineList() == null) {
      return new ArrayList<>();
    }
    return loan.getLineList().stream()
        .sorted(Comparator.comparing(LoanLine::getInstallmentDate))
        .collect(Collectors.toList());
  }

  protected List<LoanLine> orderedPlannedLines(Loan loan) {
    if (loan.getLineList() == null) {
      return new ArrayList<>();
    }
    return loan.getLineList().stream()
        .filter(line -> line.getAccountMove() == null && line.getInstallmentDate() != null)
        .sorted(Comparator.comparing(LoanLine::getInstallmentDate))
        .collect(Collectors.toList());
  }

  protected BigDecimal monthlyRate(Loan loan) {
    if (loan.getAnnualInterestRate() == null) {
      return BigDecimal.ZERO;
    }
    return loan.getAnnualInterestRate().divide(HUNDRED, MC).divide(TWELVE, MC);
  }

  protected BigDecimal insuranceOf(Loan loan) {
    return loan.getMonthlyInsuranceAmount() == null
        ? BigDecimal.ZERO
        : loan.getMonthlyInsuranceAmount();
  }

  protected BigDecimal scale(Loan loan, BigDecimal value) {
    return currencyScaleService.getScaledValue(
        value, currencyScaleService.getCurrencyScale(loan.getCurrency()));
  }

  protected void takeSnapshot(Loan loan) {
    String snapshot =
        orderedPlannedLines(loan).stream()
            .map(this::serializeLine)
            .collect(Collectors.joining(SNAPSHOT_LINE_SEPARATOR));
    loan.setScheduleSnapshot(snapshot);
  }

  protected String serializeLine(LoanLine line) {
    return String.join(
        SNAPSHOT_FIELD_SEPARATOR,
        line.getInstallmentDate().toString(),
        plain(line.getRemainingDebtBefore()),
        plain(line.getInterestAmount()),
        plain(line.getCapitalAmount()),
        plain(line.getInsuranceAmount()),
        plain(line.getTotalAmount()),
        plain(line.getRemainingDebtAfter()),
        Boolean.toString(Boolean.TRUE.equals(line.getIsManuallyModified())),
        Boolean.toString(Boolean.TRUE.equals(line.getIsDeferral())),
        Boolean.toString(Boolean.TRUE.equals(line.getIsDraftDeferral())));
  }

  protected String plain(BigDecimal value) {
    return nz(value).toPlainString();
  }

  protected BigDecimal nz(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  protected int nz(Integer value) {
    return value == null ? 0 : value;
  }

  /**
   * True when the planned installments no longer start from the remaining debt saved before the
   * deferral (they were recomputed), and no installment has been booked since the snapshot.
   */
  protected boolean isScheduleRebuiltByDeferral(Loan loan, List<LoanLine> snapshotLines) {
    List<LoanLine> plannedLines = orderedPlannedLines(loan);
    if (snapshotLines.isEmpty() || plannedLines.isEmpty()) {
      return false;
    }
    LoanLine firstSnapshotLine = snapshotLines.get(0);
    boolean bookedSinceSnapshot =
        loan.getLineList().stream()
            .anyMatch(
                line ->
                    line.getAccountMove() != null
                        && line.getInstallmentDate() != null
                        && !line.getInstallmentDate()
                            .isBefore(firstSnapshotLine.getInstallmentDate()));
    return !bookedSinceSnapshot
        && nz(plannedLines.get(0).getRemainingDebtBefore())
                .compareTo(nz(firstSnapshotLine.getRemainingDebtBefore()))
            != 0;
  }

  protected List<LoanLine> deserializeSnapshot(String snapshot) {
    List<LoanLine> lines = new ArrayList<>();
    for (String serializedLine : snapshot.split(SNAPSHOT_LINE_SEPARATOR)) {
      if (!serializedLine.isBlank()) {
        lines.add(deserializeLine(serializedLine));
      }
    }
    return lines;
  }

  protected LoanLine deserializeLine(String serializedLine) {
    String[] fields = serializedLine.split(SNAPSHOT_FIELD_SEPARATOR);
    LoanLine line = new LoanLine();
    line.setInstallmentDate(LocalDate.parse(fields[0]));
    line.setRemainingDebtBefore(new BigDecimal(fields[1]));
    line.setInterestAmount(new BigDecimal(fields[2]));
    line.setCapitalAmount(new BigDecimal(fields[3]));
    line.setInsuranceAmount(new BigDecimal(fields[4]));
    line.setTotalAmount(new BigDecimal(fields[5]));
    line.setRemainingDebtAfter(new BigDecimal(fields[6]));
    line.setIsManuallyModified(Boolean.parseBoolean(fields[7]));
    line.setIsDeferral(fields.length > 8 && Boolean.parseBoolean(fields[8]));
    line.setIsDraftDeferral(fields.length > 9 && Boolean.parseBoolean(fields[9]));
    return line;
  }

  /**
   * When a deferral installment was booked before the cancellation, the planned installments are
   * recomputed from the remaining debt after the last booked installment if they no longer follow
   * on from it.
   */
  protected void rebuildPlannedLinesFromLastBookedLine(Loan loan) throws AxelorException {
    List<LoanLine> plannedLines = orderedPlannedLines(loan);
    if (plannedLines.isEmpty()) {
      return;
    }
    LoanLine firstPlannedLine = plannedLines.get(0);
    LoanLine lastBookedLine =
        orderedLines(loan).stream()
            .filter(
                line ->
                    line.getAccountMove() != null
                        && line.getInstallmentDate() != null
                        && line.getInstallmentDate()
                            .isBefore(firstPlannedLine.getInstallmentDate()))
            .reduce((previousLine, nextLine) -> nextLine)
            .orElse(null);
    if (lastBookedLine == null
        || nz(lastBookedLine.getRemainingDebtAfter())
                .compareTo(nz(firstPlannedLine.getRemainingDebtBefore()))
            == 0) {
      return;
    }
    List<LoanLine> recomputedLines =
        loanLineComputationService.computeLinesFrom(
            loan,
            lastBookedLine.getRemainingDebtAfter(),
            firstPlannedLine.getInstallmentDate(),
            plannedLines.size());
    removePlannedLines(loan);
    recomputedLines.forEach(loan::addLineListItem);
  }

  /**
   * Chains the given installments from the remaining debt increased by the capitalized interest,
   * keeping each installment total: the interest is computed on the new remaining debt, the capital
   * takes the rest of the total and the last installment repays the remaining debt left.
   */
  protected void rebaseKeepingInstallmentTotals(
      Loan loan, List<LoanLine> lines, BigDecimal remainingDebt, BigDecimal monthlyRate) {
    BigDecimal remainingDebtBefore = remainingDebt;
    for (int i = 0; i < lines.size(); i++) {
      LoanLine line = lines.get(i);
      BigDecimal interest = scale(loan, remainingDebtBefore.multiply(monthlyRate));
      BigDecimal insurance = nz(line.getInsuranceAmount());
      BigDecimal capital =
          (i == lines.size() - 1)
              ? remainingDebtBefore
              : nz(line.getTotalAmount())
                  .subtract(interest)
                  .subtract(insurance)
                  .max(BigDecimal.ZERO)
                  .min(remainingDebtBefore);
      line.setRemainingDebtBefore(remainingDebtBefore);
      line.setInterestAmount(interest);
      line.setCapitalAmount(capital);
      line.setTotalAmount(scale(loan, interest.add(capital).add(insurance)));
      line.setRemainingDebtAfter(scale(loan, remainingDebtBefore.subtract(capital)));
      remainingDebtBefore = line.getRemainingDebtAfter();
    }
  }
}
