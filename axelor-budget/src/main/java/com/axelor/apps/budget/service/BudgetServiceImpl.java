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
package com.axelor.apps.budget.service;

import com.axelor.apps.account.db.Account;
import com.axelor.apps.account.db.AnalyticAccount;
import com.axelor.apps.account.db.AnalyticAxis;
import com.axelor.apps.account.db.AnalyticAxisByCompany;
import com.axelor.apps.account.db.AnalyticMoveLine;
import com.axelor.apps.account.db.Move;
import com.axelor.apps.account.db.MoveLine;
import com.axelor.apps.account.db.repo.AccountRepository;
import com.axelor.apps.account.db.repo.AccountTypeRepository;
import com.axelor.apps.account.db.repo.InvoiceRepository;
import com.axelor.apps.account.db.repo.MoveRepository;
import com.axelor.apps.account.service.config.AccountConfigService;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.service.CurrencyScaleService;
import com.axelor.apps.budget.db.Budget;
import com.axelor.apps.budget.db.BudgetDistribution;
import com.axelor.apps.budget.db.BudgetLevel;
import com.axelor.apps.budget.db.BudgetLine;
import com.axelor.apps.budget.db.BudgetScenarioVariable;
import com.axelor.apps.budget.db.GlobalBudget;
import com.axelor.apps.budget.db.repo.BudgetDistributionRepository;
import com.axelor.apps.budget.db.repo.BudgetRepository;
import com.axelor.apps.budget.db.repo.GlobalBudgetRepository;
import com.axelor.apps.budget.exception.BudgetExceptionMessage;
import com.axelor.apps.budget.service.compute.BudgetLineComputeService;
import com.axelor.apps.purchase.db.PurchaseOrder;
import com.axelor.apps.purchase.db.PurchaseOrderLine;
import com.axelor.apps.purchase.db.repo.PurchaseOrderRepository;
import com.axelor.apps.sale.db.SaleOrder;
import com.axelor.apps.sale.db.SaleOrderLine;
import com.axelor.apps.sale.db.repo.SaleOrderRepository;
import com.axelor.db.JPA;
import com.axelor.i18n.I18n;
import com.axelor.utils.helpers.date.LocalDateHelper;
import com.google.common.base.Strings;
import com.google.inject.persist.Transactional;
import com.google.inject.servlet.RequestScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;

@RequestScoped
public class BudgetServiceImpl implements BudgetService {

  protected BudgetRepository budgetRepository;
  protected AccountConfigService accountConfigService;
  protected BudgetDistributionRepository budgetDistributionRepository;
  protected AccountRepository accountRepo;
  protected BudgetToolsService budgetToolsService;
  protected CurrencyScaleService currencyScaleService;
  protected BudgetLineComputeService budgetLineComputeService;

  @Inject
  public BudgetServiceImpl(
      BudgetRepository budgetRepository,
      AccountConfigService accountConfigService,
      BudgetDistributionRepository budgetDistributionRepository,
      AccountRepository accountRepo,
      BudgetToolsService budgetToolsService,
      CurrencyScaleService currencyScaleService,
      BudgetLineComputeService budgetLineComputeService) {
    this.budgetRepository = budgetRepository;
    this.accountConfigService = accountConfigService;
    this.budgetDistributionRepository = budgetDistributionRepository;
    this.accountRepo = accountRepo;
    this.budgetToolsService = budgetToolsService;
    this.currencyScaleService = currencyScaleService;
    this.budgetLineComputeService = budgetLineComputeService;
  }

  @Override
  public BigDecimal computeTotalAmount(Budget budget) {
    BigDecimal total = BigDecimal.ZERO;
    if (budget.getBudgetLineList() != null) {
      for (BudgetLine budgetLine : budget.getBudgetLineList()) {
        total =
            currencyScaleService.getCompanyScaledValue(
                budget, total.add(budgetLine.getAmountExpected()));
      }
    }
    return total;
  }

  @Override
  @Transactional(rollbackOn = {RuntimeException.class})
  public List<BudgetLine> updateLines(Budget budget) {

    List<BudgetLine> budgetLineList = new ArrayList<>();

    if (budget != null) {
      budgetLineList = budget.getBudgetLineList();

      if (CollectionUtils.isNotEmpty(budgetLineList)) {
        for (BudgetLine budgetLine : budgetLineList) {
          budgetLine.setAmountCommitted(BigDecimal.ZERO);
        }
      }

      List<BudgetDistribution> budgetDistributionList =
          budgetDistributionRepository
              .all()
              .filter(
                  // Draft orders must not contribute to the committed amount.
                  "self.budget.id = ?1 AND ((self.purchaseOrderLine IS NOT NULL AND self.purchaseOrderLine.purchaseOrder.statusSelect NOT IN (?2, ?3)) OR (self.saleOrderLine IS NOT NULL AND self.saleOrderLine.saleOrder.statusSelect NOT IN (?4, ?5)))",
                  budget.getId(),
                  PurchaseOrderRepository.STATUS_CANCELED,
                  PurchaseOrderRepository.STATUS_DRAFT,
                  SaleOrderRepository.STATUS_CANCELED,
                  SaleOrderRepository.STATUS_DRAFT_QUOTATION)
              .fetch();
      Map<PurchaseOrderLine, Map<Budget, BigDecimal>> remainingAmountPerPurchaseOrderLine =
          new HashMap<>();
      Map<SaleOrderLine, Map<Budget, BigDecimal>> remainingAmountPerSaleOrderLine = new HashMap<>();
      for (BudgetDistribution budgetDistribution : budgetDistributionList) {
        LocalDate orderDate = null;
        BigDecimal amountInvoiced = BigDecimal.ZERO;
        LocalDate budgetFromDate = null;
        LocalDate budgetToDate = null;
        BigDecimal amount = BigDecimal.ZERO;

        PurchaseOrderLine purchaseOrderLine = budgetDistribution.getPurchaseOrderLine();
        SaleOrderLine saleOrderLine = budgetDistribution.getSaleOrderLine();

        if (purchaseOrderLine != null && purchaseOrderLine.getPurchaseOrder() != null) {
          PurchaseOrder purchaseOrder = purchaseOrderLine.getPurchaseOrder();
          if (purchaseOrder.getStatusSelect() == PurchaseOrderRepository.STATUS_DRAFT) {
            continue;
          }
          orderDate = purchaseOrder.getOrderDate();
          amountInvoiced =
              currencyScaleService.getCompanyScaledValue(budget, purchaseOrder.getAmountInvoiced());
          budgetFromDate = purchaseOrderLine.getBudgetFromDate();
          budgetToDate = purchaseOrderLine.getBudgetToDate();
          amount =
              purchaseOrder.getStatusSelect() == PurchaseOrderRepository.STATUS_CANCELED
                  ? budgetDistribution.getAmount().negate()
                  : budgetDistribution.getAmount();
          if (amountInvoiced.signum() != 0) {
            amount =
                getRemainingCommittedAmount(
                    remainingAmountPerPurchaseOrderLine.computeIfAbsent(
                        purchaseOrderLine, this::getRemainingCommittedAmountPerBudget),
                    budget,
                    amount);
          }

        } else if (saleOrderLine != null && saleOrderLine.getSaleOrder() != null) {
          SaleOrder saleOrder = saleOrderLine.getSaleOrder();
          if (saleOrder.getStatusSelect() == SaleOrderRepository.STATUS_DRAFT_QUOTATION) {
            continue;
          }
          orderDate =
              saleOrder.getOrderDate() != null
                  ? saleOrder.getOrderDate()
                  : saleOrder.getCreationDate();
          amountInvoiced =
              currencyScaleService.getCompanyScaledValue(budget, saleOrder.getAmountInvoiced());
          budgetFromDate = saleOrderLine.getBudgetFromDate();
          budgetToDate = saleOrderLine.getBudgetToDate();
          amount =
              saleOrder.getStatusSelect() == SaleOrderRepository.STATUS_CANCELED
                  ? budgetDistribution.getAmount().negate()
                  : budgetDistribution.getAmount();
          if (amountInvoiced.signum() != 0) {
            amount =
                getRemainingCommittedAmount(
                    remainingAmountPerSaleOrderLine.computeIfAbsent(
                        saleOrderLine, this::getRemainingCommittedAmountPerBudget),
                    budget,
                    amount);
          }
        }
        budgetLineComputeService.updateBudgetLineAmountsOnOrder(
            BigDecimal.ZERO, budget, amount, budgetFromDate, budgetToDate, orderDate);
      }
    }

    return budgetLineList;
  }

  @Override
  @Transactional(rollbackOn = {RuntimeException.class})
  public BigDecimal computeTotalAmountPaid(Budget budget) {

    List<BudgetLine> budgetLineList = budget.getBudgetLineList();
    BigDecimal totalAmountPaid = BigDecimal.ZERO;

    if (budgetLineList != null) {
      totalAmountPaid =
          budgetLineList.stream()
              .map(BudgetLine::getAmountPaid)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    budget.setTotalAmountPaid(currencyScaleService.getCompanyScaledValue(budget, totalAmountPaid));
    budgetRepository.save(budget);
    return totalAmountPaid;
  }

  @Override
  @Transactional
  public BigDecimal computeTotalAmountCommitted(Budget budget) {
    List<BudgetLine> budgetLineList = budget.getBudgetLineList();

    if (budgetLineList == null) {
      return BigDecimal.ZERO;
    }

    BigDecimal totalAmountCommitted =
        currencyScaleService.getCompanyScaledValue(
            budget,
            budgetLineList.stream()
                .map(BudgetLine::getAmountCommitted)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

    budget.setTotalAmountCommitted(totalAmountCommitted);

    return totalAmountCommitted;
  }

  @Override
  @Transactional
  public void updateBudgetDates(Budget budget, LocalDate fromDate, LocalDate toDate) {
    budget = budgetRepository.find(budget.getId());
    budget.setFromDate(fromDate);
    budget.setToDate(toDate);
    budgetRepository.save(budget);
  }

  @Override
  @Transactional
  public BigDecimal computeTotalAmountRealized(Budget budget) {

    BigDecimal totalAmountRealized = BigDecimal.ZERO;
    BigDecimal realizedWithPo = BigDecimal.ZERO;
    BigDecimal realizedWithNoPo = BigDecimal.ZERO;

    List<BudgetLine> budgetLineList = budget.getBudgetLineList();

    if (!CollectionUtils.isEmpty(budgetLineList)) {
      totalAmountRealized =
          currencyScaleService.getCompanyScaledValue(
              budget,
              budgetLineList.stream()
                  .map(BudgetLine::getAmountRealized)
                  .reduce(BigDecimal.ZERO, BigDecimal::add));
      realizedWithPo =
          currencyScaleService.getCompanyScaledValue(
              budget,
              budgetLineList.stream()
                  .map(BudgetLine::getRealizedWithPo)
                  .reduce(BigDecimal.ZERO, BigDecimal::add));

      realizedWithNoPo =
          currencyScaleService.getCompanyScaledValue(
              budget,
              budgetLineList.stream()
                  .map(BudgetLine::getRealizedWithNoPo)
                  .reduce(BigDecimal.ZERO, BigDecimal::add));

      budget.setTotalAmountRealized(totalAmountRealized);
      budget.setRealizedWithPo(realizedWithPo);
      budget.setRealizedWithNoPo(realizedWithNoPo);
    }

    return totalAmountRealized;
  }

  @Override
  public BigDecimal computeTotalSimulatedAmount(
      Move move, Budget budget, boolean excludeMoveInSimulated) {

    String query = "self.budget.id = ?1 AND self.moveLine.move.statusSelect = ?2";
    if (excludeMoveInSimulated) {
      query += " AND self.moveLine.move.id != " + move.getId();
    }
    List<BudgetDistribution> budgetDistributionList =
        budgetDistributionRepository
            .all()
            .filter(query, budget.getId(), MoveRepository.STATUS_SIMULATED)
            .fetch();
    BigDecimal simulatedAmount = BigDecimal.ZERO;
    for (BudgetDistribution budgetDistribution : budgetDistributionList) {
      simulatedAmount = simulatedAmount.add(budgetDistribution.getAmount());
    }
    budget.setSimulatedAmount(currencyScaleService.getCompanyScaledValue(budget, simulatedAmount));
    return simulatedAmount;
  }

  @Override
  public void computeTotalAvailableWithSimulatedAmount(Budget budget) {
    budget.setAvailableAmountWithSimulated(
        currencyScaleService.getCompanyScaledValue(
            budget,
            budget
                .getAvailableAmount()
                .subtract(budget.getSimulatedAmount())
                .max(BigDecimal.ZERO)));
  }

  @Override
  public void computeTotalFirmGap(Budget budget) {
    List<BudgetLine> budgetLineList = budget.getBudgetLineList();
    BigDecimal totalFirmGap = BigDecimal.ZERO;

    if (budgetLineList != null) {
      totalFirmGap =
          budgetLineList.stream()
              .map(BudgetLine::getFirmGap)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    budget.setTotalFirmGap(currencyScaleService.getCompanyScaledValue(budget, totalFirmGap));
  }

  @Override
  public List<BudgetLine> generatePeriods(Budget budget) throws AxelorException {
    if (budget.getBudgetLineList() != null && !budget.getBudgetLineList().isEmpty()) {
      List<BudgetLine> budgetLineList = budget.getBudgetLineList();
      budgetLineList.clear();
    }

    List<BudgetLine> budgetLineList = new ArrayList<BudgetLine>();
    Integer duration = budget.getPeriodDurationSelect();
    LocalDate fromDate = budget.getFromDate();
    LocalDate toDate = budget.getToDate();
    LocalDate budgetLineToDate = fromDate;
    Integer budgetLineNumber = 1;

    int c = 0;
    int loopLimit = 1000;
    while (budgetLineToDate.isBefore(toDate)) {
      if (budgetLineNumber != 1 && duration != 0) {
        fromDate = fromDate.plusMonths(duration);
      }
      if (c >= loopLimit) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_INCONSISTENCY, I18n.get(BudgetExceptionMessage.BUDGET_1));
      }
      c += 1;
      budgetLineToDate = duration == 0 ? toDate : fromDate.plusMonths(duration).minusDays(1);
      if (budgetLineToDate.isAfter(toDate)) {
        budgetLineToDate = toDate;
      }
      if (fromDate.isAfter(toDate)) {
        continue;
      }
      BudgetLine budgetLine = new BudgetLine();
      budgetLine.setFromDate(fromDate);
      budgetLine.setToDate(budgetLineToDate);
      budgetLine.setBudget(budget);
      budgetLine.setAmountExpected(
          currencyScaleService.getCompanyScaledValue(budget, budget.getAmountForGeneration()));
      budgetLine.setAvailableAmount(
          currencyScaleService.getCompanyScaledValue(budget, budget.getAmountForGeneration()));
      budgetLine.setToBeCommittedAmount(
          currencyScaleService.getCompanyScaledValue(budget, budget.getAmountForGeneration()));

      budgetLineList.add(budgetLine);
      budget.addBudgetLineListItem(budgetLine);
      budgetLineNumber++;
      if (duration == 0) {
        break;
      }
    }
    return budgetLineList;
  }

  @Override
  public BigDecimal computeToBeCommittedAmount(Budget budget) {
    BigDecimal total = BigDecimal.ZERO;
    if (budget.getBudgetLineList() != null) {
      for (BudgetLine budgetLine : budget.getBudgetLineList()) {
        total =
            currencyScaleService.getCompanyScaledValue(
                budget, total.add(budgetLine.getToBeCommittedAmount()));
      }
    }

    return total;
  }

  @Transactional
  @Override
  public void validateBudget(Budget budget, boolean checkBudgetKey) throws AxelorException {
    if (budget != null) {
      GlobalBudget globalBudget = budgetToolsService.getGlobalBudgetUsingBudget(budget);
      if (checkBudgetKey && globalBudget != null) {
        String error = computeBudgetKey(budget, globalBudget.getCompany());
        if (!Strings.isNullOrEmpty(error)) {
          throw new AxelorException(TraceBackRepository.CATEGORY_CONFIGURATION_ERROR, error);
        }
        if (Strings.isNullOrEmpty(budget.getBudgetKey())) {
          throw new AxelorException(
              TraceBackRepository.CATEGORY_NO_VALUE,
              String.format(
                  I18n.get(BudgetExceptionMessage.BUDGET_MISSING_BUDGET_KEY), budget.getCode()));
        }
      }
      budget.setStatusSelect(BudgetRepository.STATUS_VALIDATED);
      budgetRepository.save(budget);

      budget.setGlobalBudget(globalBudget);
    }
  }

  @Transactional
  @Override
  public void draftBudget(Budget budget) {
    if (budget != null) {
      budget = budgetRepository.find(budget.getId());
      budget.setStatusSelect(BudgetRepository.STATUS_DRAFT);
      budget.setActiveVersionExpectedAmountsLine(null);
    }
  }

  @Override
  public String checkPreconditions(Budget budget, Company company) {
    if (budget.getAnalyticAxis() == null || budget.getAnalyticAccount() == null) {
      return String.format(
          I18n.get(BudgetExceptionMessage.BUDGET_ANALYTIC_EMPTY),
          company.getName(),
          budget.getCode());
    }
    if (CollectionUtils.isEmpty(budget.getAccountSet())) {
      return String.format(
          I18n.get(BudgetExceptionMessage.BUDGET_ACCOUNT_EMPTY),
          company.getName(),
          budget.getCode());
    }
    return null;
  }

  @Override
  public String computeBudgetKey(Budget budget, Company company) {
    String key = computeKey(budget, company);
    if (!Strings.isNullOrEmpty(key)) {
      if (!checkUniqueKey(budget, key)) {
        return String.format(
            I18n.get(BudgetExceptionMessage.BUDGET_SAME_BUDGET_KEY), budget.getCode());
      } else {
        budget.setBudgetKey(key);
      }
    }
    return null;
  }

  @Override
  public String computeKey(Budget budget, Company company) {
    if (company != null
        && !CollectionUtils.isEmpty(budget.getAccountSet())
        && budget.getAnalyticAxis() != null
        && budget.getAnalyticAccount() != null) {
      String analyticKey =
          computeAnalyticDistributionLineKey(budget.getAnalyticAxis(), budget.getAnalyticAccount());
      if (Strings.isNullOrEmpty(analyticKey)) {
        return null;
      }
      String key = "";
      for (Account account : budget.getAccountSet()) {
        key =
            key.concat(
                String.format(";%s-%s-%s", company.getCode(), account.getCode(), analyticKey));
      }
      key = key.substring(1);
      return key;
    }
    return null;
  }

  @Override
  public String computeKey(Account account, Company company, AnalyticMoveLine analyticMoveLine) {
    if (company != null && account != null && analyticMoveLine != null) {
      String analyticKey = computeAnalyticMoveLineKey(analyticMoveLine);
      if (Strings.isNullOrEmpty(analyticKey)) {
        return null;
      }
      return company.getCode().concat(String.format("-%s-%s", account.getCode(), analyticKey));
    }
    return null;
  }

  @Override
  public String computeAnalyticMoveLineKey(AnalyticMoveLine analyticMoveLine) {
    String analyticKey = "";
    if (analyticMoveLine != null
        && analyticMoveLine.getAnalyticAxis() != null
        && analyticMoveLine.getAnalyticAccount() != null) {
      analyticKey =
          String.format(
              "%s:%s",
              analyticMoveLine.getAnalyticAxis().getCode(),
              analyticMoveLine.getAnalyticAccount().getCode());
    }

    return analyticKey;
  }

  @Override
  public String computeAnalyticDistributionLineKey(
      AnalyticAxis analyticAxis, AnalyticAccount analyticAccount) {

    if (analyticAxis != null && analyticAccount != null) {
      String analyticKey =
          String.format("%s:%s", analyticAxis.getCode(), analyticAccount.getCode());
      return analyticKey;
    }
    return null;
  }

  @Override
  public boolean checkUniqueKey(Budget budget, String key) {
    if (key != null) {
      List<Budget> repoBudgetKeys =
          budgetRepository
              .all()
              .filter(
                  "self.budgetKey is not null and self.budgetKey != '' and self.id != ?1 AND self.globalBudget.statusSelect != ?2",
                  budget.getId() != null ? budget.getId() : Long.valueOf(0),
                  GlobalBudgetRepository.GLOBAL_BUDGET_STATUS_SELECT_ARCHIVED)
              .fetch();

      if (CollectionUtils.isEmpty(repoBudgetKeys)) {
        return true;
      }
      List<String> keys = Arrays.asList(key.split(";"));

      if (!CollectionUtils.isEmpty(repoBudgetKeys) && !CollectionUtils.isEmpty(keys)) {
        for (String keyStr : keys) {
          for (Budget budgetKey : repoBudgetKeys) {
            if (budgetKey.getBudgetKey().contains(keyStr) && isInSameDates(budget, budgetKey)) {
              return false;
            }
          }
        }
        return true;
      }
    }
    return false;
  }

  @Override
  public Budget findBudgetWithKey(String key, LocalDate date) {
    List<Budget> budgetList =
        budgetRepository
            .all()
            .filter(
                "self.globalBudget.statusSelect = :statusSelect AND self.budgetKey LIKE '%"
                    + key
                    + "%'")
            .bind("statusSelect", GlobalBudgetRepository.GLOBAL_BUDGET_STATUS_SELECT_VALID)
            .fetch();
    if (!CollectionUtils.isEmpty(budgetList) && date != null) {
      for (Budget budget : budgetList) {
        if ((budget.getFromDate().isBefore(date) || budget.getFromDate().isEqual(date))
            && (budget.getToDate().isAfter(date) || budget.getToDate().isEqual(date))) {
          return budget;
        }
      }
    }
    return null;
  }

  @Override
  public Budget findBudgetByAccountWithKey(
      Account account, Company company, AnalyticMoveLine analyticMoveLine, LocalDate date) {
    Account currentAccount = account;
    int safety = 0;
    while (currentAccount != null && safety++ < 50) {
      String key = computeKey(currentAccount, company, analyticMoveLine);
      if (!Strings.isNullOrEmpty(key)) {
        Budget budget = findBudgetWithKey(key, date);
        if (budget != null) {
          if (!Boolean.TRUE.equals(budget.getAllowBudgetImputationOnChildAccounts())
              && !budget.getAccountSet().contains(account)) {
            currentAccount = currentAccount.getParentAccount();
            continue;
          }
          return budget;
        }
      }
      currentAccount = currentAccount.getParentAccount();
    }
    return null;
  }

  @Override
  @Transactional
  public void updateLinesFromMove(
      List<BudgetDistribution> budgetDistributionList,
      Move move,
      MoveLine moveLine,
      boolean excludeMoveInSimulated) {
    boolean isBudgetImputed = false;
    if (budgetDistributionList != null) {
      for (BudgetDistribution budgetDistribution : budgetDistributionList) {
        if (updateLineFromMove(budgetDistribution, move, moveLine)) {
          isBudgetImputed = true;
        }
        Budget budget = budgetDistribution.getBudget();
        if (budget != null) {
          computeTotalAmountRealized(budget);
          computeTotalFirmGap(budget);
          computeTotalSimulatedAmount(move, budget, excludeMoveInSimulated);
          computeTotalAvailableWithSimulatedAmount(budget);
          budgetRepository.save(budget);
        }
      }
      if (isBudgetImputed) {
        moveLine.setIsBudgetImputed(true);
      }
    }
  }

  @Override
  @Transactional
  public void updateBudgetLinesFromMove(Move move, boolean excludeMoveInSimulated) {

    if (move.getStatusSelect() == MoveRepository.STATUS_NEW) {
      return;
    }

    if (!CollectionUtils.isEmpty(move.getMoveLineList())) {
      move.getMoveLineList().stream()
          .filter(moveLine -> CollectionUtils.isNotEmpty(moveLine.getBudgetDistributionList()))
          .forEach(
              moveLine -> {
                updateLinesFromMove(
                    moveLine.getBudgetDistributionList(), move, moveLine, excludeMoveInSimulated);
              });
    }
  }

  @Override
  @Transactional
  public boolean updateLineFromMove(
      BudgetDistribution budgetDistribution, Move move, MoveLine moveLine) {
    if (budgetDistribution != null && budgetDistribution.getBudget() != null) {
      LocalDate date = move.getDate();
      budgetDistribution.setImputationDate(date);
      Budget budget = budgetDistribution.getBudget();
      if ((move.getStatusSelect() == MoveRepository.STATUS_ACCOUNTED
              || move.getStatusSelect() == MoveRepository.STATUS_DAYBOOK)
          && !moveLine.getIsBudgetImputed()) {
        budgetLineComputeService.updateBudgetLineAmounts(
            move,
            budget,
            budgetDistribution.getAmount(),
            moveLine.getBudgetFromDate(),
            moveLine.getBudgetToDate(),
            date);
        return true;
      } else if (move.getStatusSelect() == MoveRepository.STATUS_CANCELED) {
        budgetLineComputeService.updateBudgetLineAmounts(
            move,
            budget,
            budgetDistribution.getAmount().negate(),
            moveLine.getBudgetFromDate(),
            moveLine.getBudgetToDate(),
            date);
      }
    }
    return false;
  }

  @Override
  public void createBudgetKey(Budget budget, Company company) throws AxelorException {
    if (budget == null || company == null) {
      return;
    }

    if (budgetToolsService.checkBudgetKeyInConfig(company)) {
      String errorMessage = this.checkPreconditions(budget, company);

      if (!Strings.isNullOrEmpty(errorMessage)) {
        throw new AxelorException(TraceBackRepository.CATEGORY_CONFIGURATION_ERROR, errorMessage);
      }
      errorMessage = this.computeBudgetKey(budget, company);
      if (!Strings.isNullOrEmpty(errorMessage)) {
        throw new AxelorException(TraceBackRepository.CATEGORY_CONFIGURATION_ERROR, errorMessage);
      }
    } else {
      budget.setBudgetKey("");
    }
  }

  @Override
  public String getAccountIdList(Long companyId, int budgetType) {
    if (companyId > 0) {
      List<String> accountTypeList = new ArrayList<>();

      switch (budgetType) {
        case GlobalBudgetRepository.GLOBAL_BUDGET_BUDGET_TYPE_SELECT_PURCHASE_AND_INVESTMENT:
          accountTypeList.add(AccountTypeRepository.TYPE_IMMOBILISATION);
          accountTypeList.add(AccountTypeRepository.TYPE_CHARGE);
        case GlobalBudgetRepository.GLOBAL_BUDGET_BUDGET_TYPE_SELECT_PURCHASE:
          accountTypeList.add(AccountTypeRepository.TYPE_CHARGE);
          break;
        case GlobalBudgetRepository.GLOBAL_BUDGET_BUDGET_TYPE_SELECT_SALE:
          accountTypeList.add(AccountTypeRepository.TYPE_INCOME);
          break;
        case GlobalBudgetRepository.GLOBAL_BUDGET_BUDGET_TYPE_SELECT_INVESTMENT:
          accountTypeList.add(AccountTypeRepository.TYPE_IMMOBILISATION);
          break;
      }

      List<Account> accountList =
          accountRepo
              .all()
              .filter(
                  "self.accountType.technicalTypeSelect IN (:accountTypeList) "
                      + "AND self.company.id = :companyId "
                      + "AND self.statusSelect = :statusNew")
              .bind("accountTypeList", accountTypeList)
              .bind("companyId", companyId.toString())
              .bind("statusNew", AccountRepository.STATUS_ACTIVE)
              .fetch();

      if (CollectionUtils.isNotEmpty(accountList)) {
        return accountList.stream()
            .map(Account::getId)
            .map(Object::toString)
            .collect(Collectors.joining(","));
      }
    }

    return "(0)";
  }

  @Override
  public String getAccountDomainWithParents(Long companyId, int budgetType) throws AxelorException {
    String originalIds = getAccountIdList(companyId, budgetType);

    if ("(0)".equals(originalIds)) {
      return "self.id IN (0)";
    }

    Set<Long> closure =
        Arrays.stream(originalIds.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .map(Long::valueOf)
            .collect(Collectors.toCollection(HashSet::new));

    Set<Long> frontier = new HashSet<>(closure);
    int safety = 0;
    while (!frontier.isEmpty() && safety++ < 50) {
      List<Long> parents =
          JPA.em()
              .createQuery(
                  "SELECT a.parentAccount.id FROM Account a "
                      + "WHERE a.id IN :ids AND a.parentAccount IS NOT NULL",
                  Long.class)
              .setParameter("ids", frontier)
              .getResultList();
      frontier = parents.stream().filter(closure::add).collect(Collectors.toSet());
    }

    return "self.id IN ("
        + closure.stream().map(String::valueOf).collect(Collectors.joining(","))
        + ")";
  }

  @Override
  public boolean isInSameDates(Budget budget, Budget budgetKey) {
    if (budget != null
        && budget.getFromDate() != null
        && budget.getToDate() != null
        && budgetKey != null
        && budgetKey.getFromDate() != null
        && budgetKey.getToDate() != null) {
      return !((budget.getFromDate().isAfter(budgetKey.getFromDate())
              && budget.getFromDate().isAfter(budgetKey.getToDate()))
          || (budget.getToDate().isBefore(budgetKey.getFromDate())
              && budget.getToDate().isBefore(budgetKey.getToDate())));
    }
    return false;
  }

  @Override
  public void checkDatesOnBudget(Budget budget) throws AxelorException {
    if (budget == null) {
      return;
    }

    checkBudgetParentDates(budget);
    checkBudgetLinesDates(budget);
  }

  @Override
  public void checkBudgetParentDates(Budget budget) throws AxelorException {
    if (budget == null
        || (budget.getBudgetLevel() == null && budget.getGlobalBudget() == null)
        || budget.getFromDate() == null
        || budget.getToDate() == null) {
      return;
    }
    LocalDate parentFromDate = null;
    LocalDate parentToDate = null;
    if (budget.getBudgetLevel() != null) {
      parentFromDate = budget.getBudgetLevel().getFromDate();
      parentToDate = budget.getBudgetLevel().getToDate();
    } else if (budget.getGlobalBudget() != null) {
      parentFromDate = budget.getGlobalBudget().getFromDate();
      parentToDate = budget.getGlobalBudget().getToDate();
    }

    if (budget.getFromDate() == null
        || budget.getToDate() == null
        || (budget.getFromDate().isBefore(parentFromDate))
        || (budget.getToDate().isAfter(parentToDate))) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          String.format(I18n.get(BudgetExceptionMessage.WRONG_DATES_ON_BUDGET), budget.getCode()));
    }
  }

  @Override
  public void checkBudgetLinesDates(Budget budget) throws AxelorException {
    if (budget != null && !CollectionUtils.isEmpty(budget.getBudgetLineList())) {
      List<BudgetLine> budgetLineList = new ArrayList(budget.getBudgetLineList());
      BudgetLine budgetLine = null;
      while (!CollectionUtils.isEmpty(budgetLineList)) {
        budgetLine = budgetLineList.get(0);
        if (budgetLine.getFromDate().isBefore(budget.getFromDate())
            || budgetLine.getToDate().isAfter(budget.getToDate())) {
          throw new AxelorException(
              TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
              String.format(
                  I18n.get(BudgetExceptionMessage.WRONG_DATES_ON_BUDGET_LINE), budget.getCode()));
        }
        budgetLineList.remove(budgetLine);
        if (!CollectionUtils.isEmpty(budgetLineList)) {
          for (BudgetLine bl : budgetLineList) {
            if (LocalDateHelper.isBetween(
                    budgetLine.getFromDate(), budgetLine.getToDate(), bl.getFromDate())
                || LocalDateHelper.isBetween(
                    budgetLine.getFromDate(), budgetLine.getToDate(), bl.getToDate())) {
              throw new AxelorException(
                  TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
                  String.format(
                      I18n.get(BudgetExceptionMessage.BUDGET_LINES_ON_SAME_PERIOD),
                      budget.getCode()));
            }
          }
        }
      }
    }
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void getUpdatedBudgetLineList(Budget budget, LocalDate fromDate, LocalDate toDate)
      throws AxelorException {

    if (!CollectionUtils.isEmpty(budget.getBudgetLineList())) {
      budget = budgetRepository.find(budget.getId());
      if (budget.getPeriodDurationSelect() == null) {
        budget.setPeriodDurationSelect(0);
      }
      budget.setAmountForGeneration(getAmountForRegeneration(budget));
      generatePeriods(budget);
      budgetRepository.save(budget);
    }
  }

  /**
   * Amount given to each line when the periods are regenerated after a dates update. A budget on a
   * single period carries its whole expected amount on its only line. A budget split in several
   * periods keeps its amount for each line, restored from its first line when it is empty, and
   * never takes the expected amount of the budget, which is the sum of all its lines.
   */
  protected BigDecimal getAmountForRegeneration(Budget budget) {
    if (budget.getPeriodDurationSelect() == BudgetRepository.BUDGET_PERIOD_SELECT_ONE_TIME) {
      return budget.getTotalAmountExpected();
    }
    if (budget.getAmountForGeneration().signum() != 0) {
      return budget.getAmountForGeneration();
    }
    return budget.getBudgetLineList().stream()
        .min(Comparator.comparing(BudgetLine::getFromDate))
        .map(BudgetLine::getAmountExpected)
        .orElse(BigDecimal.ZERO);
  }

  @Override
  public List<Long> getAnalyticAxisInConfig(Company company) throws AxelorException {
    List<Long> idList = new ArrayList<Long>();
    if (company != null) {
      List<AnalyticAxisByCompany> analyticAxisByCompanyList =
          accountConfigService.getAccountConfig(company).getAnalyticAxisByCompanyList();
      if (!CollectionUtils.isEmpty(analyticAxisByCompanyList)) {
        analyticAxisByCompanyList.stream()
            .filter(AnalyticAxisByCompany::getIncludeInBudgetKey)
            .forEach(axis -> idList.add(axis.getAnalyticAxis().getId()));
      }
    }
    return idList;
  }

  @Override
  public void validateBudgetDistributionAmounts(
      List<BudgetDistribution> budgetDistributionList, BigDecimal amount, String code)
      throws AxelorException {
    if (!CollectionUtils.isEmpty(budgetDistributionList)) {
      BigDecimal totalAmount =
          budgetDistributionList.stream()
              .map(BudgetDistribution::getAmount)
              .reduce(BigDecimal::add)
              .orElse(BigDecimal.ZERO);
      if (this.isGreaterThan(
          totalAmount, amount, budgetDistributionList.stream().findFirst().get())) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_INCONSISTENCY,
            I18n.get(BudgetExceptionMessage.BUDGET_EXCEED_ORDER_LINE_AMOUNT),
            code);
      }
    }
  }

  protected boolean isGreaterThan(
      BigDecimal amount1, BigDecimal amount2, BudgetDistribution budgetDistribution) {
    amount1 = currencyScaleService.getCompanyScaledValue(budgetDistribution, amount1);
    amount2 = currencyScaleService.getCompanyScaledValue(budgetDistribution, amount2);

    return amount1.compareTo(amount2) > 0;
  }

  @Override
  public void computeAvailableFields(Budget budget) {
    budget.setAvailableAmount(
        (budget
                .getTotalAmountExpected()
                .subtract(budget.getRealizedWithPo())
                .subtract(budget.getRealizedWithNoPo()))
            .max(BigDecimal.ZERO));
    computeTotalAvailableWithSimulatedAmount(budget);
    computeTotalFirmGap(budget);
  }

  @Override
  @Transactional
  public void archiveBudget(Budget budget) {
    if (budget != null) {
      budget.setArchived(true);
      budgetRepository.save(budget);
    }
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void generateLineFromGenerator(
      Budget budget, BudgetLevel parent, GlobalBudget globalBudget) throws AxelorException {
    Budget optBudget = budgetRepository.copy(budget, true);
    optBudget.setFromDate(globalBudget.getFromDate());
    optBudget.setToDate(globalBudget.getToDate());
    optBudget.setTypeSelect(BudgetRepository.BUDGET_TYPE_SELECT_BUDGET);
    optBudget.setSourceSelect(BudgetRepository.BUDGET_SOURCE_AUTO);
    optBudget.setAmountForGeneration(
        currencyScaleService.getCompanyScaledValue(budget, budget.getTotalAmountExpected()));
    optBudget.setAvailableAmount(
        currencyScaleService.getCompanyScaledValue(budget, budget.getTotalAmountExpected()));
    optBudget.setAvailableAmountWithSimulated(
        currencyScaleService.getCompanyScaledValue(budget, budget.getTotalAmountExpected()));
    optBudget.setBudgetStructure(null);
    optBudget.setGlobalBudget(globalBudget);
    generatePeriods(optBudget);
    if (parent != null) {
      parent.addBudgetListItem(optBudget);
    }
    budgetRepository.save(optBudget);
  }

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void generateLineFromGenerator(
      BudgetScenarioVariable budgetScenarioVariable,
      BudgetLevel parent,
      Map<String, Object> variableAmountMap,
      GlobalBudget globalBudget)
      throws AxelorException {
    Budget optBudget = new Budget();
    optBudget.setCode(budgetScenarioVariable.getCode());
    optBudget.setName(budgetScenarioVariable.getName());
    optBudget.setFromDate(globalBudget.getFromDate());
    optBudget.setToDate(globalBudget.getToDate());
    optBudget.setStatusSelect(BudgetRepository.STATUS_DRAFT);
    optBudget.setTypeSelect(BudgetRepository.BUDGET_TYPE_SELECT_BUDGET);
    optBudget.setSourceSelect(BudgetRepository.BUDGET_SOURCE_AUTO);
    optBudget.setCategory(budgetScenarioVariable.getCategory());
    optBudget.setCompany(globalBudget.getCompany());
    BigDecimal calculatedAmount =
        currencyScaleService.getCompanyScaledValue(
            parent,
            ((BigDecimal)
                variableAmountMap.getOrDefault(budgetScenarioVariable.getCode(), BigDecimal.ZERO)));
    optBudget.setAmountForGeneration(calculatedAmount);
    optBudget.setTotalAmountExpected(calculatedAmount);
    optBudget.setAvailableAmount(calculatedAmount);
    optBudget.setAvailableAmountWithSimulated(optBudget.getAmountForGeneration());
    optBudget.setPeriodDurationSelect(0);
    generatePeriods(optBudget);
    if (parent != null) {
      parent.addBudgetListItem(optBudget);
    }
    if (globalBudget != null) {
      globalBudget.addBudgetListItem(optBudget);
    }

    budgetRepository.save(optBudget);
  }

  protected BigDecimal getRemainingCommittedAmount(
      Map<Budget, BigDecimal> remainingAmountPerBudget, Budget budget, BigDecimal amount) {
    BigDecimal remainingAmount = remainingAmountPerBudget.getOrDefault(budget, BigDecimal.ZERO);
    BigDecimal committedAmount = amount.min(remainingAmount).max(BigDecimal.ZERO);
    remainingAmountPerBudget.put(budget, remainingAmount.subtract(committedAmount));
    return committedAmount;
  }

  protected Map<Budget, BigDecimal> getRemainingCommittedAmountPerBudget(
      PurchaseOrderLine purchaseOrderLine) {
    return computeRemainingCommittedAmountPerBudget(
        purchaseOrderLine.getBudgetDistributionList(),
        budgetDistributionRepository
            .all()
            .filter(
                "self.invoiceLine.purchaseOrderLine = :purchaseOrderLine"
                    + " AND self.invoiceLine.invoice.statusSelect = :ventilated")
            .bind("purchaseOrderLine", purchaseOrderLine)
            .bind("ventilated", InvoiceRepository.STATUS_VENTILATED)
            .fetch());
  }

  protected Map<Budget, BigDecimal> getRemainingCommittedAmountPerBudget(
      SaleOrderLine saleOrderLine) {
    return computeRemainingCommittedAmountPerBudget(
        saleOrderLine.getBudgetDistributionList(),
        budgetDistributionRepository
            .all()
            .filter(
                "self.invoiceLine.saleOrderLine = :saleOrderLine"
                    + " AND self.invoiceLine.invoice.statusSelect = :ventilated")
            .bind("saleOrderLine", saleOrderLine)
            .bind("ventilated", InvoiceRepository.STATUS_VENTILATED)
            .fetch());
  }

  protected Map<Budget, BigDecimal> computeRemainingCommittedAmountPerBudget(
      List<BudgetDistribution> orderLineBudgetDistributionList,
      List<BudgetDistribution> ventilatedBudgetDistributionList) {
    Map<Budget, BigDecimal> remainingAmountPerBudget = new HashMap<>();
    if (CollectionUtils.isEmpty(orderLineBudgetDistributionList)) {
      return remainingAmountPerBudget;
    }
    for (BudgetDistribution orderLineBudgetDistribution : orderLineBudgetDistributionList) {
      budgetToolsService.fillAmountPerBudgetMap(
          orderLineBudgetDistribution.getBudget(),
          orderLineBudgetDistribution.getAmount(),
          remainingAmountPerBudget);
    }
    for (BudgetDistribution ventilatedBudgetDistribution : ventilatedBudgetDistributionList) {
      remainingAmountPerBudget.computeIfPresent(
          ventilatedBudgetDistribution.getBudget(),
          (budget, remainingAmount) ->
              remainingAmount.subtract(getSignedAmount(ventilatedBudgetDistribution)));
    }
    remainingAmountPerBudget.replaceAll((budget, amount) -> amount.max(BigDecimal.ZERO));
    return remainingAmountPerBudget;
  }

  protected BigDecimal getSignedAmount(BudgetDistribution ventilatedBudgetDistribution) {
    BigDecimal absoluteAmount = ventilatedBudgetDistribution.getAmount().abs();
    int operationTypeSelect =
        ventilatedBudgetDistribution.getInvoiceLine().getInvoice().getOperationTypeSelect();
    return operationTypeSelect == InvoiceRepository.OPERATION_TYPE_SUPPLIER_REFUND
            || operationTypeSelect == InvoiceRepository.OPERATION_TYPE_CLIENT_REFUND
        ? absoluteAmount.negate()
        : absoluteAmount;
  }
}
