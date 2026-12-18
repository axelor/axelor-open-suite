## [8.5.38] (2026-12-18)

### Fixes
#### Base

* Unit conversion: fixed new, changed or deleted unit conversions being ignored for up to 10 minutes.
* Team: fixed the follow and the team menu entry not removed when the last member or a follower is removed from the team form.
* Address: fixed address field titles shown in English for a French user on a database without demo data.
* Currency conversion: fixed the ECB rate update stopping for every currency when one currency could not be retrieved.
* Sequence: fixed script prefix and suffix options missing on expense and fixed asset sequences, and refused on sequences with a yearly or monthly reset.

#### Account

* Analytic accounting: fixed the analytic structure and the related accounts trees showing analytic accounts instead of analytic axes.
* Invoice: fixed a technical printing error shown instead of the missing printing settings message when ventilating or printing a ventilated invoice.
* Invoice term: fixed an error when changing the PFP validator of a term opened from a move line.
* Invoice: compute the invoice category for all invoice types, allow it to be filled from draft status, keep it when already filled and check it on server side at ventilation when printed.
* Account: fixed the VAT of works (704) and of commissions, rentals and staff provision (7082 to 7084) being due at invoicing instead of at payment in the French chart of accounts and demo data.
* Partner: fixed the partner reference and name kept on move lines after merging duplicated partners.
* Invoice: fixed VAT on payment counted twice when paying a customer invoice with a holdback.
* Doubtful customer batch: fixed every invoice after a failing one being reported in anomaly.

#### Bank Payment

* Payment mode: removed the 'International Direct Debit' bank order type from the selection as no process or file format is implemented for it.
* Bank order file format: added the pain.001.001.09.ict file format (national treasury transfer).
* Bank order file format: added the pain.001.001.03.sci.voi and pain.001.001.09.sci.voi file formats (SEPA instant credit transfer with verification of payee).
* Bank order file format: added the pain.001.001.02.sct.voi, pain.001.001.03.sct.voi and pain.001.001.09.sct.voi file formats (SEPA credit transfer with verification of payee).
* Bank order: added the support of BBAN and other bank details identifiers on the pain.001.001.09 credit transfer export.
* Bank order file format: added the pain.001.001.03.sci, pain.001.001.09.sci, pain.001.001.03.sct.int and pain.001.001.09.sct.int file formats (SEPA instant credit transfer).

#### Budget

* Budget: fixed partly invoiced orders no longer counted in the committed amount after a recompute.

#### Contract

* Contract: fixed the default payment mode on customer and supplier YEB contracts so that the generated credit notes can be validated.
* Contract: fixed a negative quantity on the invoice of a time-prorated contract when a contract line starts after the invoiced period; such a line is no longer invoiced for that period.
* Contract: fixed customer YEB/YER contracts being numbered with the supplier contract sequence.
* Contract: fixed grouped invoicing mixing the lines of the contracts on the invoice and separating the titles from their lines.
* Contract batch: fixed the invoicing batch invoicing archived contracts that are not shown in the concerned contracts.
* Contract batch: fixed the next contracts of a customer going into anomaly after an invoice with many lines.
* Contract: fixed the invoice line description showing "null" and a period ending before it starts when the contract line has no description or starts after the invoiced period.
* Contract: fixed the lines of several contracts being mixed and the pack totals being wrong on a grouped or merged invoice.

#### Human Resource

* Expense: fixed the analytic distribution of kilometric lines staying at zero.

#### Production

* Sale order line: included the subcontracting cost of outsourced operations in the cost price with the editable tree.
* Interco: fixed the quantity to produce on sale orders generated from an intercompany purchase order, so that 'Generate production order' now creates the manufacturing orders.

#### Project

* Project task: fixed sub-tasks created from the project task grid not taking the time unit of their parent task.

#### Purchase

* Purchase order: fixed the unit price incl. tax replaced by the catalog price on lines with frozen fields.
* Purchase order: fixed the fiscal position tax equivalence not applied to lines without product when the fiscal position changes.

#### Sale

* Sale order: the sub-lines are now archived with the version of the quotation and recovered with it, and the recovered lines are no longer archived.
* Sale order: fixed the fiscal position tax equivalence not applied to the tax of a line without product.

#### Stock

* Stock move: fixed tracking numbers staying reserved after merging planned stock moves.
* Incoterm: fixed the demo data codes translated in French, outdated names and the obsolete DAT rule replaced by DPU.
* Stock move: fixed the weight of grouped lines on the stock move printing.
* Stock move: fixed line sequences generated at 0 or repeated on generated stock moves.

#### Supplier Management

* Supplier request: fixed the purchase order total not updated after accepting a request from the menu, and the generated purchase orders not using the request's available quantity, estimated receipt date and the supplier's product name.
* Supplier consultation: fixed the purchase order generation that failed as soon as one line had no accepted supplier request, and that ordered the same lines again on each click.
* Purchase order: fixed duplication copying the supplier requests and the selected supplier of the order lines.

#### Supply Chain

* Sale order: fixed packaging estimation creating only half of the boxes when the product has a product packaging.
* Accounting cut-off: fixed receipts and deliveries invoiced after the closing date being missing or under-provisioned in the preview and the generated moves.
* Customer credit: fixed used credit counting twice the payments that already have an accounting entry when payment entries are not generated.
* Logistical form: fixed the quantity remaining to package of delivery lines after a change of real quantity or the removal of a packaging.

#### Talent

* Appraisal: fixed sending an appraisal without any warning when no email could be sent.

#### Intervention

* Intervention: fixed the survey not being generated when an intervention is planned from the mobile application.
* Intervention API: fixed the outdated version returned when adding or removing an equipment on an intervention with a generated survey.


### Developer

#### Base

- `TeamRepository` is now bound to the new `TeamBaseRepository` in axelor-base.
- `TeamProjectRepository` now extends `TeamBaseRepository` and is bound on `TeamBaseRepository`
  instead of `TeamRepository`.
- `MailFollowerRepository` is now bound to the new `MailFollowerBaseRepository` in axelor-base,
  which overrides `unfollow(MailFollower)`.

#### Account

Added `checkPrintingSettings(Invoice)` to `InvoicePrintService`.

---

- Removed `InvoiceCategoryServiceImpl#isInvoiceCategoryApplicable`.
- Removed the action `action-invoice-validate-check-invoice-category`, replaced by
  `InvoiceServiceImpl#checkInvoiceCategory` called in `ventilate`.

```sql
-- 1 = Draft: the invoice category will be computed at validation
UPDATE account_invoice SET invoice_category_select = NULL
WHERE status_select = 1 AND invoice_category_select IS NOT NULL;

DELETE FROM meta_action WHERE name = 'action-invoice-validate-check-invoice-category';
```

---

- Added `manageMoveLinePartnerFields(Partner)` to `DuplicateObjectsAccountObserver`, called from
  `onDuplicateObjectsAfterRemove`: when partners are merged, it updates the `partnerId`, `partnerFullName` and,
  if the original partner has a reference, the `partnerSeq` of the move lines of the original partner whose
  `partnerId` is another partner, from the original partner.

#### Bank Payment

The 'International Direct Debit' value (4) of the `bankpayment.bank.order.type.select` selection is no longer offered in the
`orderTypeSelect` fields of the `bank-payment-payment-mode-form` view extension. Projects that implemented a process for this
bank order type must override these fields to add the value back to their `selection-in`.

---

New bank order file format pain.001.001.09.ict for the national treasury transfer (intra-group).
The file is the pain.001.001.09 credit transfer file, with the TREA category purpose and no
service level in the payment type information of the payment instruction. The file is sent
through EBICS with the code of the file format, which the bank must enable on the EBICS
contract. Customers using pain.xxx.cfonb160.ict must switch their payment modes to the new file
format.

The new BankOrderFile00100109ICTService generates this file; the files of the existing formats
are unchanged.

Existing installations must run the following migration script, which creates the file format
when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), '49', 'pain.001.001.09.ict',
       5, (SELECT id FROM base_currency WHERE code = 'EUR'),
       'pain.001.001.09.ict - Virement de trésorerie (intra groupe)',
       'Remise de virement de trésorerie (intra groupe) - Version 9',
       true, '1', false, 'structured'
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = 'pain.001.001.09.ict');
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for the new file format, otherwise the sending fails.

---

New bank order file formats for the SEPA instant credit transfer with verification of payee:
pain.001.001.03.sci.voi and pain.001.001.09.sci.voi (CFONB file format codes). They generate the
same file as the pain.001.001.03.sci and pain.001.001.09.sci file formats, with the INST local
instrument. The file is sent through EBICS with the code of the file format.

Existing installations must run the following migration script, which creates the two file
formats when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), v.import_id, v.code,
       1, (SELECT id FROM base_currency WHERE code = 'EUR'),
       v.code || ' - Virement SEPA instantané avec vérification du bénéficiaire',
       'Remise de virement SEPA instantané avec vérification du bénéficiaire - Version '
         || v.file_version,
       true, '1', false, v.address_format
FROM (VALUES ('47', 'pain.001.001.03.sci.voi', '3', 'none'),
             ('48', 'pain.001.001.09.sci.voi', '9', 'structured'))
     AS v(import_id, code, file_version, address_format)
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = v.code);
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for each new file format, otherwise the sending fails.

---

New bank order file formats pain.001.001.02.sct.voi, pain.001.001.03.sct.voi and
pain.001.001.09.sct.voi (SEPA credit transfer with verification of payee, CFONB VoP guide).
Each format generates the same file as the SEPA credit transfer format of the same version
(.sct), and is sent through EBICS with its code as file format.

Existing installations must run the following migration script, which creates the three file
formats when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), v.import_id, v.code,
       1, (SELECT id FROM base_currency WHERE code = 'EUR'),
       v.code || ' - Virement SEPA avec vérification du bénéficiaire',
       'Remise de virement SEPA avec vérification du bénéficiaire - Version ' || v.file_version,
       true, '1', false, v.address_format
FROM (VALUES ('40', 'pain.001.001.02.sct.voi', '2', 'none'),
             ('41', 'pain.001.001.03.sct.voi', '3', 'none'),
             ('42', 'pain.001.001.09.sct.voi', '9', 'structured'))
     AS v(import_id, code, file_version, address_format)
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = v.code);
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for each new file format, otherwise the sending fails.

---

The pain.001.001.09 export (SCT and XCT) now identifies the sender and receiver accounts according
to the identifier type of their bank: IBAN (unchanged), National with <Othr><Id/><SchmeNm><Cd>BBAN</Cd></SchmeNm></Othr>,
or Other with <Othr><Id/></Othr>. The pain.001.001.09.xct file format now accepts the IBAN,
National and Other identifiers in the init data.

Existing installations can run the following script to accept the BBAN and other identifiers on
the pain.001.001.09.xct file format:

```sql
UPDATE bankpayment_bank_order_file_format
    SET bank_details_type_select = '0,1,2'
    WHERE order_file_format_select = 'pain.001.001.09.xct' AND bank_details_type_select = '1';
```

---

New bank order file formats for the SEPA instant credit transfer: pain.001.001.03.sci and
pain.001.001.09.sci (CFONB file format codes), pain.001.001.03.sct.int and
pain.001.001.09.sct.int (codes used by some banks). Both codes of a version generate the same
file: the SEPA credit transfer file of that version, with the INST local instrument in the
payment type information of the payment instruction. In pain.001.001.09, the creditor agent is
omitted when the BIC of the receiver bank is unknown. The file is sent through EBICS with the
code of the file format.

The new BankOrderFile00100103SCIService and BankOrderFile00100109SCIService generate these
files. BankOrderFile00100103Service#createPaymentTypeInformation and
BankOrderFile00100109Service#createCreditorAgent were extracted to be overridden; the files of
the existing formats are unchanged.

Existing installations must run the following migration script, which creates the four file
formats when missing:

```sql
INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), v.import_id, v.code,
       1, (SELECT id FROM base_currency WHERE code = 'EUR'),
       v.code || ' - Virement SEPA instantané',
       'Remise de virement SEPA instantané - Version ' || v.file_version,
       true, '1', false, v.address_format
FROM (VALUES ('43', 'pain.001.001.03.sci', '3', 'none'),
             ('44', 'pain.001.001.03.sct.int', '3', 'none'),
             ('45', 'pain.001.001.09.sci', '9', 'structured'),
             ('46', 'pain.001.001.09.sct.int', '9', 'structured'))
     AS v(import_id, code, file_version, address_format)
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = v.code);
```

With the EBICS module, when the EBICS partner has bank order services configured, a service
must be added for each new file format, otherwise the sending fails.

#### Contract

Removed `findContractsInList(List<Long>)` from `BatchContractInvoicing`.

---

Invoice lines generated from a contract no longer take the sequence of the contract line, they are numbered in generation order.
`InvoiceServiceImpl#getInvoiceLinesFromInvoiceList`, used by every invoice merge, now numbers the lines of all the merged invoices with a single counter, keeping the order of each invoice.

#### Human Resource

Added `ExpenseAnalyticService` as a constructor parameter of `KilometricExpenseServiceImpl`.

The kilometric fields of `expense-line-kilometric-grid` and `expense-line-kilometric-form` now call
`action-kilometric-allowance-group-compute` and `action-kilometric-allowance-group-compute-distance`.

#### Production

- Added `OperationOrderOutsourceCostService` with `getProductUnit(Product)`, `computeQty(Long, Unit)` and `computeSubcontractingCost(Set<Product>, long, Company)`.
- Added `computeSubTotalCostPrice(SaleOrderLineDetails, SaleOrder, SaleOrderLine)` to `SaleOrderLineDetailsPriceService`.
- Added `OperationOrderOutsourceCostService` as a constructor parameter of `OperationOrderOutsourceServiceImpl`.
- Added `ProdProcessLineComputationService` and `OperationOrderOutsourceCostService` as constructor parameters of `SaleOrderLineDetailsPriceServiceImpl` and `SaleOrderLineCostPriceComputeProductionServiceImpl`.

#### Sale

- `SaleOrderLineTaxService.setTaxEquiv(SaleOrder, SaleOrderLine)` now throws `AxelorException`.
- Added `TaxService` as a constructor parameter of `SaleOrderLineTaxServiceImpl`.

#### Stock

`StockMoveService.setMergedStatus(StockMove)` now throws `AxelorException`.

#### Supply Chain

- Added `getQtyInvoicedAtDate(StockMoveLine, LocalDate)` to `StockMoveLineServiceSupplychain`.
- `StockMoveLineServiceSupplychain.getAmountNotInvoiced(StockMoveLine, boolean, boolean, boolean)` and
  `getAmountNotInvoiced(StockMoveLine, PurchaseOrderLine, SaleOrderLine, boolean, boolean, boolean)` now take a
  `LocalDate` move date as second parameter.
- Added `getStockMoveLineIdsToPreview(AccountingBatch)` to `AccountingCutOffSupplyChainService`.
- `AccountingCutOffSupplyChainService.getStockMoveLines(Batch)` now throws `AxelorException`.
- `AccountingCutOffSupplyChainServiceImpl.checkStockMoveLine` now takes a `LocalDate` move date as last parameter
  and throws `AxelorException`.
- The domain of the action `action-supplychain-batch-view-preview-stock-move-lines-to-process` is now
  `self.id IN :_stockMoveLineIdList`, computed by `getStockMoveLineIdsToPreview(AccountingBatch)`.

---

Added `computeQtyRemainingToPackage(Long, BigDecimal)` to `PackagingStockMoveLineService`.

Packagings removed with the delete icon of a logistical form were only detached from it and stayed
in the database with their sub-packagings and lines, still counted as packaged on their delivery
lines. The following script deletes the top-level packagings without logistical form or sale order
whose deliveries are all on a logistical form, with their sub-packagings and lines, and recomputes
the quantity remaining to package of the delivery lines concerned. Please check data before
applying.

```sql
WITH RECURSIVE orphan_packaging AS (
  SELECT p.id
  FROM supplychain_packaging p
  WHERE p.parent_packaging IS NULL
    AND p.logistical_form IS NULL
    AND p.sale_order IS NULL
    AND NOT EXISTS (
      SELECT 1
      FROM supplychain_packaging_stock_move_set s
      JOIN stock_stock_move sm ON sm.id = s.stock_move_set
      WHERE s.supplychain_packaging = p.id
        AND sm.logistical_form IS NULL)
  UNION ALL
  SELECT child.id
  FROM supplychain_packaging child
  JOIN orphan_packaging parent ON child.parent_packaging = parent.id
),
updated_stock_move_line AS (
  UPDATE stock_stock_move_line sml
  SET qty_remaining_to_package = sml.real_qty - COALESCE(
        (SELECT SUM(pl.qty)
         FROM supplychain_packaging_line pl
         WHERE pl.stock_move_line = sml.id
           AND NOT EXISTS (SELECT 1 FROM orphan_packaging o WHERE o.id = pl.packaging)), 0),
      version = sml.version + 1
  WHERE sml.id IN (
    SELECT pl.stock_move_line
    FROM supplychain_packaging_line pl
    JOIN orphan_packaging o ON o.id = pl.packaging)
),
deleted_packaging_line AS (
  DELETE FROM supplychain_packaging_line
  WHERE packaging IN (SELECT id FROM orphan_packaging)
),
deleted_stock_move_link AS (
  DELETE FROM supplychain_packaging_stock_move_set
  WHERE supplychain_packaging IN (SELECT id FROM orphan_packaging)
)
DELETE FROM supplychain_packaging
WHERE id IN (SELECT id FROM orphan_packaging);
```

## [8.5.37] (2026-12-10)

### Fixes
#### Base

* Company: fixed bank details with an invalid IBAN being saved from the company form.
* Data backup: fixed translations of translatable fields not being saved in the backup and restored.
* Period: fixed the adjustment history end date left empty when an adjusted period was permanently closed or closed with its fiscal year.
* Sale order: fixed addresses created from the delivery or invoicing address field not being typed as delivery or invoicing address of the customer.

#### Account

* Move: fixed the empty PFP validator and missing PFP buttons on manual purchase moves when PFP on supplier refunds is disabled.
* Debt recovery: fixed debts coming from a move without invoice that never went past the first reminder level.
* Payment session: improved the performance of cancelling a session and searching due terms.
* Fixed asset: fixed the fiscal and IFRS first depreciation dates that could be saved before the acquisition date, which then blocked any later save.
* Move: fixed the 'Generate counterpart' button hidden on treasury journals with the payment functional origin, and the counterpart using the bank account of another company bank details in multi-bank.
* Payment voucher: fixed the confirmed customer and supplier payment filters showing canceled payments instead of confirmed ones, and removed the redundant 'Customer payments waiting for deposit slip' filter.
* Fixed asset: fixed the disposal dated the first service date failing because of a zero-amount depreciation entry.
* Invoice: fixed the bank details modified on the invoice not being applied to the invoice terms that are in a payment session but not selected in it.
* Invoice: fixed the company bank details selection that only offered the factors' bank accounts on supplier invoices and credit notes of a factorized customer.
* Move: fixed simulated moves generated by the closure/opening batch that were reconciled together and could no longer be deleted.
* Partner: fixed the balance and used credit of the kept partner not being updated after merging duplicate partners.
* Cheque rejection: fixed the payment voucher list that never showed any voucher.
* Partner general ledger: fixed the running balance that was not reset for each partner or account.
* Invoice payment: fixed an error written in the server logs when registering a payment from an invoice.
* Accounting batch: fixed the close/open annual accounts batch failing without end date when the result is zero.
* Journal: fixed the name and code still being editable on an active journal without moves.
* Invoice: fixed the deletion of an unmodified invoice term on a ventilated invoice, which was saved without error and left part of the total without any term.
* Invoice: fixed an unclear error message when invoicing an order line whose tax comes from the product accounting configuration, and added a warning on sale order and invoice lines when the tax is not allowed on the accounting account.
* Reimbursement: fixed the CFONB export failing with a technical error instead of asking to configure the bank address when the beneficiary's bank details have no domiciliation.

#### Bank Payment

* Bank order: fixed the cancellation of a payment session bank order that sometimes restored the offset credit note amount twice on the invoice term.
* Direct debit: fixed instalments of a payment schedule that pay off their invoice not being added to the bank order generated by the batch.

#### Contract

* Contract: fixed supplier contract lines proposing the sale price and sales unit of the product instead of the purchase price (or supplier catalog price) and purchase unit.

#### Sale

* Sale order: fixed an error when generating the order from a quotation containing a stock-managed product while quotations and orders are split.
* Sale order: fixed the currently ordered amount of the order confirmation pop-up ignoring line discounts and differing from the generated order.
* Configurator creator: fixed the export failing when an attribute targets a custom model.
* Sale order: fixed new quotations saved without status or number when the company has an incomplete stock or sales configuration.

#### Stock

* Stock move, purchase request, timesheet: fixed the status that could still be changed through the generic REST API by saving a linked record or with a mass update.

#### Supplier Management

* Purchase order line: fixed the concurrent modification error when saving the order after accepting a supplier request from the line.

#### Supply Chain

* Sale order: fixed purchase order generation taking non-purchasable products and lines not supplied by purchase.
* Stock rules batch: fixed a stock rule in error preventing the purchase orders of the following stock rules from being generated.


### Developer

#### Base

- Added `getInvalidIbanList(List<BankDetails>)` to `BankDetailsService`.
- Added `action-company-iban-check-on-save` at the start of the `onSave` of `company-form`.

#### Account

`DebtRecoveryService.isInvoiceSetNew(DebtRecovery, LocalDate, Set<Invoice>)` now also takes the invoice term
set of the previous run: `isInvoiceSetNew(DebtRecovery, LocalDate, Set<Invoice>, Set<InvoiceTerm>)`.

---

- Added `action-fixed-asset-validate-check-fiscal-first-depreciation-date` and
  `action-fixed-asset-validate-check-ifrs-first-depreciation-date` to the action group
  `action-group-fixed-asset-onsave`: the fiscal one after `action-fixed-asset-category-record-compute-duration`,
  only if `depreciationPlanSelect` contains "1", "3" or "4"; the IFRS one after
  `action-fixed-asset-validate-check-first-depreciation-date`, only if `depreciationPlanSelect` contains "4".
  Both come before `action-group-account-fixed-asset-failover-control`.

---

Added `AppAccountService` as a constructor parameter of `MoveCounterPartServiceImpl`.

---

- Removed the filter `payment-voucher-filters-customer-payments-waiting-for-deposit-slip` from the search filters
  `payment-voucher-filters`.
- The filters `payment-voucher-filters-confirmed-customer-payments` and `payment-voucher-filters-confirmed-supplier-payments`
  now target the confirmed status (`statusSelect = 2`) instead of the canceled one (`statusSelect = 3`).

---

- Added `removeSimulatedMoveReconciles(Move)` to `MoveRemoveService`: it unreconciles and deletes the
  reconciles of a simulated move, and is now called by `MoveManagementRepository#remove` for any move that is not
  new (it does nothing unless the move is simulated).

---

- Removed the action `action-attrs-account-journal-readonly-if-account-in-move-line`, and its calls from
  `action-journal-group-on-load-actions` and `action-journal-group-on-new-actions`.
- Removed the `$isReadOnly` field and the `readonlyIf` conditions of the `name`, `code` and `company`
  fields from `journal-form`. Customizations referencing `$isReadOnly` must be adapted.

```sql
DELETE FROM meta_action WHERE name = 'action-attrs-account-journal-readonly-if-account-in-move-line';
```

---

- Added `getTaxNotAuthorizedOnAccountMessage(Set<TaxLine>, Product, Account, boolean)` to `InvoiceLineCheckService`.
- Added `getTaxNotAuthorizedOnAccountMessage(SaleOrderLine, SaleOrder)` to `SaleOrderLineCheckSupplychainService`.
- Added `AccountManagementAccountService` and `InvoiceLineCheckService` as constructor parameters of
  `SaleOrderLineCheckSupplychainServiceImpl`.
- Added the protected method `checkProductTaxLineSetAuthorizedOnAccount(InvoiceLine)` to `InvoiceLineGenerator`,
  called by `createInvoiceLine` when the taxes are taken from the product accounting configuration
  (`determineTaxLine()`).

#### Bank Payment

- Added `InvoicePaymentRepository` and `InvoiceTermPaymentRepository` as constructor parameters of
  `MoveCancelBankPaymentServiceImpl`.

#### Contract

- Added `SupplierCatalogService` as a constructor parameter of `ContractLineServiceImpl`.

#### Sale

- `SaleOrderConfirmController.computeCurrentlyTotalOrdered(SaleOrder, List<Map<String, Object>>)` now
  throws `AxelorException`.
- Added the `SaleOrderSplitComputeService` service and its `SaleOrderSplitComputeServiceImpl`
  implementation (`computeAmountToOrder(SaleOrder, Map<Long, BigDecimal>)`), bound in `SaleModule`. The
  implementation constructor takes `SaleOrderRepository`, `SaleOrderLineRepository`,
  `SaleOrderLineOnChangeService` and `SaleOrderComputeService`.

---

Added `setDraftStatus(SaleOrder)` to `SaleOrderInitValueService`.

#### Stock

- Added `checkNestedStatusUnchanged(Class, Map, Class)` to `WorkflowStatusGuardService`.
- Added `checkMassUpdateStatusUnchanged(Map)` to `WorkflowStatusGuardService`.
- Added the abstract `WorkflowStatusGuardObserver` (axelor-base), extended by
  `StockMoveStatusGuardObserver`, `PurchaseRequestStatusGuardObserver` and
  `TimesheetStatusGuardObserver`.
- A generic save (`/ws/rest`) that carries a stock move, purchase request or timesheet with its
  version and a new `statusSelect` inside another record, and `updateMass` with `statusSelect` on
  these models, are now refused.

#### Supplier Management

A supplier request accepted from the purchase order line popup is no longer saved right away: it is applied on screen and saved with the purchase order.
The `Accept` button of `purchase-order-supplier-line-form` now calls `action-purchase-order-supplier-line-group-accept` instead of
`save,action-purchase-order-supplier-line-method-accept,save`.

#### Supply Chain

- Added `checkPurchasableSaleSupply(Product)` to `ProductService`.
- Added `CompanyRepository` as a constructor parameter of `ProductServiceImpl` and
  `ProductServicePurchaseImpl`.
- Added `checkPurchasable(SaleOrderLine, Company)` to `SaleOrderPurchaseService`.
- Added `ProductCompanyService` as a constructor parameter of `SaleOrderPurchaseServiceImpl`.
- Added `checkPurchasableSaleSupply(SaleOrder)` to `SaleOrderLineCheckSupplychainService`.
- Added `ProductCompanyService` as a constructor parameter of `SaleOrderLineCheckSupplychainServiceImpl`.
- Added the action `action-product-method-check-purchasable-sale-supply` to the action group
  `action-group-product-onsave`.

## [8.5.36] (2026-12-04)

### Fixes
#### Base

* User preferences: fixed the trading name list showing the trading names of other companies and the trading name not being emptied when the active company changes.
* Tax line: fixed the name and full name of a tax line without a value, and they no longer load the base app configuration.

#### Account

* Trading name: fixed the analytic distribution template panel being hidden when the company's analytic distribution type is 'Per trading name'.
* Move: fixed the reversal of a move with non-deductible VAT that failed on the tax amount check.
* Fixed asset: fixed untranslated field labels in the disposal wizard.
* Move template: fixed move generation blocked when the partner to debit and the partner to credit are different.
* Accounting: fixed the validation of a reconcile group proposal keeping an orphan reconcile, without any message, when the payment difference move could not be generated.
* Debt recovery: fixed terms of invoices blocked for debt recovery still listed in the invoice terms concerned by the debt recovery.
* Invoice: fixed the invoice terms keeping the old bank details when the bank details, the partner or the payment mode of the invoice changed.
* Move line: the shift into irrecoverable from a move line is now refused when the move is not generated from an invoice, when the account is not a customer account or when the line is already settled.
* Move: fixed the payment difference move description not filled with the journal label.
* Invoice printing: fixed the linked advance payments amount and the total to pay on balance invoices with several advance payment imputations.

#### Bank Payment

* Bank reconciliation: fixed the automatic accounting generating moves for only part of the bank statement lines when the reconciliation has more than 10 lines.

#### Budget

* Budget: fixed the ventilation of supplier invoices failing with a MissingPropertyException on the original invoice requirement.

#### Contract

* Contract: fixed the duplication of an active contract, the copy is now in draft without start date and the original contract is no longer modified.

#### CRM

* Partner: fixed the access error and incomplete form when a user with read-only rights on partners opens a customer, supplier or prospect.
* Opportunity dashboards: fixed won opportunities charts by salesperson and by lead source counting opportunities of every status.
* Partner: fixed the size filled from the Sirene API, which did not match the employee range returned by the API.

#### Production

* Sale configurator: fixed an error when regenerating a quotation line from a configurator that does not generate a product.
* Manufacturing order: fixed the error 'Format specifier' displayed instead of the message when planning a manufacturing order before today's date.

#### Quality

* Quality alert: fixed the Reference column displayed twice in the grid view.

#### Stock

* Stock move line: the partner of the stock move now opens its form in the pop-up from the stock move line form.
* Stock move: fixed 'Ship/Receive all products' and 'Fill real quantities' shown on realized, merged and canceled stock moves.
* Stock location: fixed the 'Include out of stock products' setting ignored by the financial data printing when Business Project is installed.


### Developer

#### Base

`AppBaseServiceImpl#getNbDecimalDigitForTaxRate()` no longer calls `getAppBase()`: it reads only the
`nbDecimalDigitForTaxRate` value, without triggering a flush, and returns `DEFAULT_NB_DECIMAL_DIGITS`
when there is no base app configuration or no value. Overrides must keep this behaviour, as the
method is called from the computed name and full name of `TaxLine`.

#### Account

- Added `letterOrThrow(ReconcileGroup)` to `ReconcileGroupLetterService`.
- Added `PaymentService` as a constructor parameter of `ReconcileGroupLetterServiceImpl`.

---

- Added `updateInvoiceTermsBankDetails(Invoice)` to `InvoiceTermService`.
- Added `action-invoice-method-update-invoice-term-bank-details` at the end of the action group
  `action-group-account-invoice-partner-onchange-client`.
- Added `action-invoice-method-update-invoice-term-bank-details` at the end of the action group
  `action-invoice-group-payment-mode-onchange`.

---

Added `IrrecoverableService#checkMoveLineCanPassInIrrecoverable`, called by `MoveLineController#passInIrrecoverable`
before shifting the move line into irrecoverable. The invoice and payment schedule paths are unchanged.

#### Bank Payment

`BankReconciliationMoveGenerationServiceImpl#generateMovesAutoAccounting` now reads the bank reconciliation lines
ordered by id, 10 at a time, resuming after the last line read (`self.id > :lastId`) instead of using an offset
without sort order. Overrides must keep a stable reading order, as the lines are modified while they are read.

#### CRM

Removed the `partnerStatus` field from the `action-partner-record-set-from-crm` action.

---

`CrmPartnerGenerateServiceImpl#getEmployeeCountCode(int)` is deprecated and no longer used: the Sirene
API returns an INSEE employee range code, not an employee count. The new method
`getSizeSelect(String)` converts this code into the value of the selection `crm.lead.size.select`.
It returns 0, the empty value of the field, for the code "00" (no employee): the size of the partner
is then emptied and the range of the legal unit is no longer used. It returns null for the code "NN"
(non-employer unit), and the range of the legal unit is used instead.

#### Stock

The `IncludeOutOfStock` parameter of the `StockLocation XLSX` BIRT template now has the import id
`745` instead of `741`. On a database that already ran the 8.5.33 script, run:

```sql
UPDATE base_birt_template_parameter p SET import_id = '745'
FROM base_birt_template t
WHERE t.id = p.birt_template AND t.import_id = '123' AND p.name = 'IncludeOutOfStock';

INSERT INTO base_birt_template_parameter (id, version, name, type, value, birt_template, import_id)
SELECT nextval('base_birt_template_parameter_seq'), 0, 'IncludeOutOfStock', 'boolean',
       '${hasVariable(''IncludeOutOfStock'')?IncludeOutOfStock:StockLocation?.includeOutOfStock}',
       t.id, CASE t.import_id WHEN '27' THEN '740' ELSE '745' END
FROM base_birt_template t
WHERE t.import_id IN ('27', '123')
  AND NOT EXISTS (SELECT 1 FROM base_birt_template_parameter p
                  WHERE p.birt_template = t.id AND p.name = 'IncludeOutOfStock');
```

## [8.5.35] (2026-11-27)

### Fixes
#### Base

* Upgrade to AOP 7.4.15
* PDF signature: fixed a memory leak after a hot redeployment of the application when PDF files were digitally signed.
* Sale order/Purchase order: fixed the server error when selecting the tax number, and similar errors on project, product, invoice and other forms.
* User: fixed the message asking to select an active company when creating a user, which did not say at which step to fill it in.
* Product: fixed economic manufacturing order quantity shown for bought semi-finished products and hidden for produced ones.

#### Account

* Accounting batch: fixed the reimbursement export always reporting an anomaly and not generating the CFONB transfer file.
* Move: fixed generated tax lines ignoring the VAT system selected on the original line.
* Payment schedule: fixed direct debit of the next schedule lines failing once one of the schedule invoices is fully paid.
* Invoice: fixed the ventilation error message showing the first ventilated invoice date after the invoice date instead of the last one.
* DAS2: fixed payments reconciled after their payment date being declared in the year of the reconciliation.
* Reimbursement: an inactive default bank account is no longer used, the reimbursement is created with the 'To validate' status and without bank account.
* Invoice term: fixed substitute PFP validators not being able to validate or refuse the invoice terms of the validator they replace, and not seeing them in 'My awaiting PFP'.
* Accounting cut-off: fixed the origin of generated moves, which used the provisional number of the original move instead of its origin.
* Move: fixed the cut off wizard dates remaining editable once the cut off move has been generated.
* Payment session: fixed no term being retrieved when the recipient type is Employee.

#### Bank Payment

* Payment session: fixed payment moves not generated at bank order realization when the bank order is confirmed automatically.
* Accounting batch: fixed the direct debit of payment schedules posting a second payment move for the same instalment when the accounting trigger of the payment mode is Immediate.
* Bank details: fixed the camt.053 bank statement lines missing from the bank details tree and the bank details balance button.
* Bank reconciliation: fixed 'Multiple reconciles' giving no confidence index colour, splitting an already split line on the full statement amount, and showing the statement remaining amount on every line instead of the line's own remaining amount.
* Bank reconciliation: fixed the analytic distribution template of the bank reconciliation line being ignored when validating the reconciliation.
* Bank reconciliation: fixed the date of the unreconciled move lines in the printing.

#### Budget

* Budget: fixed the budget checks not being run when ventilating an invoice if another module overrides the ventilate buttons.
* Budget: fixed the simulated amount of the budget and of the global budget staying at 0 when an account move with a budget imputation is simulated.
* Invoice: hide the budget distribution table in mono budget
* Global budget: fixed the amount of each line replaced by the expected amount when updating the dates, and recomputed the expected amount after the periods are regenerated.

#### CRM

* Opportunity: fixed events being duplicated when duplicating an opportunity.
* Event: the 'Create event' action from the Tools menu now keeps the opportunity of the source event.

#### Fleet

* Vehicle: fixed the empty name of vehicles created by import or through the API.
* Fleet : fixed inconsistent demo data (vehicle acquisition dates, contracts linked to a vehicle with costs, employee drivers, fuel logs in the past).

#### Helpdesk

* Ticket: the status API used by the mobile application no longer starts, stops or cancels a timer when 'Manage Timer' is disabled.
* Helpdesk: the help of the SLA option no longer mentions alerts that do not exist, and the French labels of the SLA policy form ('Apply on', 'Reach stage') and of the 'SLA completed' indicator have been corrected.
* Ticket: fixed the start date not being saved when starting a ticket, and the end date not being set when closing a ticket from the screen or the mobile app.
* Helpdesk: fixed the 'Current tickets' menu listing resolved and closed tickets, the 'Resolved' bars of the ticket charts ignoring closed tickets, the SLA charts computing their percentages on all the tickets of the database instead of those of the SLA and staying empty for an SLA without team, and the 'User' field of the SLA charts per user proposing no user.
* Ticket: fixed the SLA policy selection: the minimum priority now includes higher priorities, the stage to reach is required and the most specific policy is applied.
* Helpdesk: fixed email fetching failing on emails that are not replies to an email sent from the application.

#### Human Resource

* Project: fixed the help of the option that excludes a project from the timesheet editor, which described the opposite behaviour.

#### Maintenance

* Equipment maintenance: fixed the cycle-based maintenance period being editable although the preventive maintenance batch does not use it.

#### Purchase

* Purchase order line: fixed the A.T.I. unit price doubled when a non-deductible tax is set with the VAT, also on the generated invoices, receptions and invoice lines.

#### Stock

* Stock move, purchase request, timesheet: the status can no longer be changed through the generic REST API, only through the record actions. A realized stock move can no longer be realized a second time.
* Stock location: fixed the empty total sale value in the location financial data printing.

#### Supplier Management

* Supplier request: fixed the unit price of supplier offers being rounded to 2 decimals instead of using the number of decimal digits configured for unit prices, and the accepted offer price not being used on the generated supplier purchase orders.

#### Supply Chain

* Purchase order: cancelling a purchase order is now blocked, without cancelling any receipt, when one of its receipts cannot be cancelled.
* Sale order: fixed the invoiced amount counting the pack total when the end of pack line shows the total.
* Accounting cut-off: fixed the empty not invoiced amount and the missing cut-off entry for deliveries and receipts without order.
* Mass customer stock move invoicing: fixed the deliveries offered when the validation step for invoicing is enabled.
* Invoicing: fixed sale orders invoiced twice from the order and from its deliveries, and receipts invoiced again after a refund.


### Developer

#### Bank Payment

- `action-bank-details-view-show-bank-statement-lines` and
  `action-bank-details-view-show-bank-statement-lines-final-balance` now open
  `BankStatementLine` with the new grid `bank-statement-line-bank-details-grid` and the form
  `bank-statement-line-form` instead of `bank-statement-line-afb-120-grid` and
  `bank-statement-line-afb-120-form`.
- The search filters `bank-statement-line-afb-120-filters` now target `BankStatementLine`.

---

Added `MoveLineComputeAnalyticService` and `AnalyticLineService` as constructor parameters of
`BankReconciliationValidateService`.

#### Budget

```sql
DELETE FROM meta_action WHERE name IN ('action-budget-invoice-group-ventilate-button', 'action-budget-invoice-group-validate-and-ventilate-button');
```

---

`BudgetToolsServiceImpl#computeBudgetAmountMap` (used by `BudgetComputeServiceImpl#computeBudgetFieldsWithLines`
on every budget save, and by the budget form) now keeps the current `simulatedAmount` of the budget instead of
resetting it to zero, and computes `availableAmountWithSimulated` from it. The simulated amount is not derived from the
budget lines, it is set by `BudgetService#computeTotalSimulatedAmount` from the simulated moves.

Existing databases: the simulated amount of a budget that currently has simulated moves is corrected the next time one of
its moves is simulated, accounted in daybook or deleted. No migration script is provided.

#### Helpdesk

The constructor of `TicketUpdateRestServiceImpl` has a new injected parameter: `AppHelpdeskService`.

Implementations extending this class must accept and forward the new constructor parameter.

---

The action groups `action-ticket-group-on-start` and `action-ticket-group-on-close` have been changed and now call
the new action groups `action-ticket-group-fill-start-date` and `action-ticket-group-fill-end-date`.
Modules overriding `action-ticket-group-on-start` or `action-ticket-group-on-close` must apply this change too.

`TicketUpdateRestServiceImpl` has a new protected method `fillEndDate(Ticket, LocalDateTime)`, used by
`handleStop` and `handleClose`.

---

Added getResolvedAndClosedStatusIds() to TicketStatusService. Custom classes implementing this
interface without extending TicketStatusServiceImpl must implement it.

The action helpdesk.ticket.current of the 'Current tickets' menu is now an action-method calling
TicketController.showCurrentTickets(), which excludes the resolved and closed statuses of the
helpdesk configuration. The SQL datasets of the ticket and SLA charts of the helpdesk dashboards
and the domain of the user search field of the SLA charts per user have changed. Views overriding
them by name in custom modules keep their previous behaviour. The SLA charts per team now count
all the tickets of the selected SLA and no longer filter on the active team of the assignee.

---

TicketServiceImpl.computeSLA: an SLA policy now matches a ticket when its minimum priority is
empty or lower than or equal to the priority of the ticket (it was compared by equality). Among the
matching policies whose stage to reach is not reached yet, the applied one is the most specific: a
policy with a team before a policy for any team, then a policy with a ticket type before a policy
for any type, then the highest minimum priority (empty counts as the lowest), then the closest
stage to reach, then the smallest id. New protected methods getMatchingSlaList(Ticket),
getSlaTeam(Ticket) and getSlaComparator().

The stage to reach is now required in the SLA policy form (sla-form); the domain is unchanged. SLA
policies without a stage to reach have not been applied since 8.0.0 and are still not applied: fill
their stage to reach to apply them. To list them:

```sql
SELECT id, name FROM helpdesk_sla WHERE reach_stage_ticket_status IS NULL;
```

The SLA policy and the deadline of the existing tickets are recomputed at their next save only.

#### Purchase

- Added `TaxRateService` as a constructor parameter of `ProductPriceServiceImpl`.
- Changed the `TaxService` constructor parameter of `PurchaseOrderStockServiceImpl` to `TaxAccountService`.
- Changed the `TaxService` constructor parameter of `InvoiceLineOrderServiceImpl` to `TaxAccountService`.

#### Stock

The new `WorkflowStatusGuardService.checkStatusUnchanged(repository, json)` (axelor-base) refuses a
generic save (`/ws/rest`, web client) that changes the `statusSelect` of an existing record sent
with its current version. It is called from the `validate()` method of
`StockMoveManagementRepository`, `PurchaseRequestManagementRepository` and `TimesheetHRRepository`:
overrides of `validate()` in subclasses must call `super.validate(json, context)`. Record creation,
records nested in the save of another record and mass updates are not checked.

Custom code or integrations that changed `statusSelect` of stock moves, purchase requests or
timesheets through `/ws/rest` must use the record actions or the dedicated `/ws/aos` API instead.

#### Supplier Management

-- Script
ALTER TABLE suppliermanagement_purchase_order_supplier_line ALTER COLUMN price TYPE numeric(20,10);

#### Supply Chain

Added `AppSupplychainService` as a constructor parameter of `StockMoveMultiInvoiceServiceImpl`.

---

- Added `checkInvoiceLineQuantities(Invoice)` to `SaleOrderInvoiceService`.
- Added `updateSaleOrderStockMoveInvoicing(SaleOrder)` to `StockMoveInvoiceService`.
- Added `UnitConversionService` and `InvoiceLineRepository` as constructor parameters of
  `SaleOrderInvoiceServiceImpl`, `SaleOrderInvoiceContractServiceImpl` and `SaleOrderBudgetServiceImpl`.
- Added `SaleOrderInvoiceService` as a constructor parameter of `StockMoveMultiInvoiceServiceImpl`.
- Removed `allocateInvoiceLines` and `allocateUnlinkedInvoiceLines` from `StockMoveInvoiceServiceImpl`.
- Removed the action `action-app-supplychain-validate-invoice-generation`.

```sql
DELETE FROM meta_action WHERE name = 'action-app-supplychain-validate-invoice-generation';
```

## [8.5.34] (2026-11-19)

### Fixes
#### Supply Chain

* Invoice: fixed the error preventing the ventilation and the cancellation of an invoice linked to a sale or purchase order.

## [8.5.33] (2026-11-13)

### Fixes
#### Base

* Upgrade to AOP 7.4.14
* User: fixed the save failing on a raw SQL error when the email of the partner is already used by another user.
* Partner: fixed the error displayed when opening the indicators from a customer form.
* ABC analysis: fixed cumulated percentages not reaching exactly 100 % on the last line, which could leave the last product without a class.
* Product: the shipping costs product checkbox is now available on service products, a shipping costs product created from the sales configuration is a sellable service by default, and shipping cost lines are no longer included in deliveries and receptions whatever the product type.
* Partner: fixed the duplicate registration number check skipped when editing a partner and missing numbers written with dots, slashes or dashes.
* MAP : Fix the Suppliers, Customers and Prospects maps being very slow with thousands of geolocated partners.

#### Account

* Account: fixed the error when updating the status of several accounts, journals, analytic accounts or analytic journals at once.
* Invoice: fixed invoice category not being filled for advance payment invoices.
* Fixed asset: the depreciation end date is now filled from the depreciation schedule and displayed on the fixed asset form.
* Account: fixed an error when saving an account after unchecking 'Analytic distribution authorized'.
* Demo data: the financial discount accounts 665000 and 765000 now have a VAT system so that a payment session with a financial discount can be validated.
* Move: duplicating a move now relinks the copied analytic reverse and revision lines to the copied original lines, so a new analytic revision of the copy no longer reverses an already revised line twice.
* Invoice: the 'Unpaid' and 'Unpaid Due' filters now only return ventilated invoices, and the 'With Payment Rejected' filter, which always returned nothing, was removed.
* Fixed asset: fixed the depreciation and derogatory moves generated on disposal being dated at the end of the fiscal year instead of the disposal date.
* Doubtful customer batch: the generated doubtful customer moves are now linked to the batch, so the 'Account moves' button of the batch displays them.
* Invoice: no longer print the technical texts `Used to load InvoiceLineProc`, `Used to load InvoiceProc` and `Used to load TimesheetLineProc` at the top of the invoice report in DOC and XLS, and in PDF when a header height is set.
* Reimbursement batches: fixed supplier invoices and customer advances being reimbursed, customers still in debit being refunded, and generate reimbursements failing for every partner.
* Debt recovery: fixed the reminder level going back to the first step after the oldest invoice was paid.
* Invoice: fixed missing analytic, budget and cut-off dates on the non-deductible tax charged on the original account when several invoice lines use the same account.
* Accounting report: fixed the account type filter not being applied when printing the partner balance.

#### Bank Payment

* Bank order: added the pain.001.001.09 international credit transfer export.

#### Budget

* Budget: fixed spelling and grammar mistakes in the French help of the option checking the available budget on purchase orders.

#### Contract

* Contract: fixed an error when clicking 'Show contract' on a contract version that is not a pending amendment.

#### CRM

* Event: fixed the search filters not working from the 'My CRM events' calendar menu.

#### Human Resource

* Project template: fixed the project creation failing when the user assigned to a task template has no employee.

#### Production

* Bill of materials: fixed 'Not manage stock' not set on bill of materials lines generated from sale orders and written on the component's bill of materials instead.
* Manufacturing order: fixed stock moves and operations of merged manufacturing orders staying planned.
* Bill of materials: fixed the missing quantity message on phases when the quantities shown are identical.
* Manufacturing order: fixed the quantity to produce being divided by the bill of materials quantity when generated from the production order wizard, a sale order in editable tree display, the calculation of requirements or stock rules.

#### Purchase

* Purchase request: fixed the error displayed when emptying the product of a purchase request line.
* Call for tender: fixed duplication copying the offers.
* Call for tenders: fixed missing French translation of the supplier offer titles.

#### Quality

* Quality improvement: fixed the empty subject and content of the email sent for decision and action distributions.
* QI action distribution: the generated file now uses the file name script of the printing template.

#### Sale

* Configurator: fixed 'Duplicate with configurators' keeping the original product on lines whose product depends on a relational attribute.
* Sale order: fixed title and start of pack lines missing from orders generated by the quotation split.
* Sale order: fixed the margin of foreign currency orders computed with today's exchange rate instead of the rate at the creation date.
* Turnover study: fixed the turnover by product chart splitting a product by line description and counting pack totals twice.
* Sale order : the order lines generated from a quotation no longer inherit the cumulated ordered quantity of the quotation line, the ordered quantity is only displayed on quotation lines, and the deletion of a line coming from the quotation stays blocked with a dedicated message.

#### Stock

* Stock move: fixed automatic tracking number selection (FIFO/LIFO) choosing tracking numbers in alphabetical order instead of their order of entry into stock.
* Stock location: the 'Stock locations financial data' printing now respects the 'Include out of stock products' setting of the stock location.
* Stock move: fixed a new backorder being created each time a partially realized stock move is planned again, without cancelling the previous one.
* Tracking number: the barcode file of a tracking number created by a process is now named with the id of the tracking number instead of null.

#### Supply Chain

* Sale/Purchase order: fixed the invoiced amount of orders in a foreign currency when the exchange rate changed before invoicing.
* Stock move line: fixed the unit price being recomputed on quantity change for lines without order.
* MRP: fixed sale orders generated from a quotation not being selectable in the sale orders selector.
* Invoice: fixed the ventilation error on an invoice line whose unit is converted into the stock move unit with a formula based on the product.
* Timetable: fixed lines marked as invoiced before their invoice was ventilated and lines that could not be invoiced again after their invoice was cancelled.

#### Talent

* Training: fixed missing French translation of the employee list in the mass training registration popup.


### Developer

#### Base

The following service interface has new methods:

- `UserService#setEmailFromPartner(User)`.
- `UserService#checkEmailUnicity(User)`.

Custom implementations of `UserService` must implement the new interface methods.

#### Account

The depreciation end date of a fixed asset is now computed on save from its last economic
depreciation line. The following script fills it on existing fixed assets:

```sql
UPDATE account_fixed_asset fixed_asset
SET depreciation_end_date = last_depreciation.depreciation_end_date
FROM (
  SELECT fixed_asset_line.fixed_asset, MAX(fixed_asset_line.depreciation_date) AS depreciation_end_date
  FROM account_fixed_asset_line fixed_asset_line
  WHERE fixed_asset_line.fixed_asset IS NOT NULL
  GROUP BY fixed_asset_line.fixed_asset
) last_depreciation
WHERE last_depreciation.fixed_asset = fixed_asset.id;
```

---

`DoubtfulCustomerService.createDoubtFulCustomerMove(Move, Account, String)` and
`DoubtfulCustomerService.createDoubtFulCustomerRejectMove(MoveLine, Account, String)` now return
the generated move instead of `void`. Implementations overriding these methods must update their
return type.

---

`DebtRecoveryService.isInvoiceSetNew(DebtRecovery, LocalDate)` now also takes the invoice set of the
previous run: `isInvoiceSetNew(DebtRecovery, LocalDate, Set<Invoice>)`.

---

The non-deductible tax charged on the original account is now split into one move line per
invoice line, weighted by the deductible tax of each line.

The following service constructor has a new injected parameter:

- `MoveLineCreateBudgetServiceImpl`: `BudgetDistributionService`.

`MoveLineCreateServiceImpl#fillIfChargeOnOriginalAccount(Tax, Invoice, Move, MoveLine)` has been
removed, use `MoveLineCreateServiceImpl#fillNonDeductibleTaxMoveLineWithInvoiceLine(MoveLine, InvoiceLine, Company)` instead.

Added `TaxInvoiceLine#getInvoiceLineSetByTaxConfiguration()`.

`MoveLineCreateService#createMoveLineForAutoTax` has a new `Map<MoveLine, Map<String, MoveLine>> nonDeductibleTaxMoveLineMap`
parameter, holding the non-deductible tax move lines charged on the original account by charge move line.
`MoveLineTaxServiceImpl#computeMoveLineTax` has the same new parameter.

Implementations extending `MoveLineCreateBudgetServiceImpl` must accept and forward the new constructor parameter.

#### Bank Payment

New bank order file format pain.001.001.09.xct (international credit transfer, IBAN only), with
a structured postal address and a transfer currency that can differ from the bank details
currency. The init data now also sets allowOrderCurrDiffFromBankDetails on every file format.

Existing installations must run the following migration script, which sets
allowOrderCurrDiffFromBankDetails to false on the existing file formats where it is not filled,
and creates the pain.001.001.09.xct file format when missing:

```sql
UPDATE bankpayment_bank_order_file_format
    SET allow_order_curr_diff_from_bank_details = false
    WHERE allow_order_curr_diff_from_bank_details IS NULL;

INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select,
     allow_order_curr_diff_from_bank_details, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), '39', 'pain.001.001.09.xct',
       3, (SELECT id FROM base_currency WHERE code = 'EUR'),
       'pain.001.001.09.xct - Virement international',
       'Remise de virement international - Version 9', true, '1', true, 'structured'
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format
                  WHERE order_file_format_select = 'pain.001.001.09.xct');
```

#### Production

Added `AppProductionService` as a constructor parameter of `ProdProcessService`.

#### Sale

Replaced `addEndOfPackLines(SaleOrder, SaleOrder)` by `addNonStandardLines(SaleOrder, SaleOrder)` in
`SaleOrderSplitServiceImpl`.

#### Stock

The `StockLocation` report has a new `IncludeOutOfStock` parameter, filled by two new
`BirtTemplateParameter` rows in the stock data-init (templates `StockLocation PDF` and
`StockLocation XLSX`). Data-init is not replayed on an existing database: until the rows exist,
the printing keeps its previous behavior (all lines). On an existing database, run:

```sql
INSERT INTO base_birt_template_parameter (id, version, name, type, value, birt_template, import_id)
SELECT nextval('base_birt_template_parameter_seq'), 0, 'IncludeOutOfStock', 'boolean',
       '${hasVariable(''IncludeOutOfStock'')?IncludeOutOfStock:stockLocation?.includeOutOfStock}',
       t.id, CASE t.import_id WHEN '27' THEN '740' ELSE '745' END
FROM base_birt_template t
WHERE t.import_id IN ('27', '123')
  AND NOT EXISTS (SELECT 1 FROM base_birt_template_parameter p
                  WHERE p.birt_template = t.id AND p.name = 'IncludeOutOfStock');
```

---

- Added `getBackorder(StockMove)` to `StockMoveService`.
- Added `action-stock-move-method-check-backorder-before-plan` to the action-group
  `action-group-stock-stockmove-plan-click`.

#### Supply Chain

`SaleOrderInvoiceServiceImpl.getAmountVentilated` and
`PurchaseOrderInvoiceServiceImpl.getAmountVentilated` now return the amount in the order currency
instead of the company currency.

---

Copied sale order lines, such as the lines of an order generated from a quotation, had an empty
delivered quantity. The following script sets it to 0 on existing lines.

```sql
UPDATE sale_sale_order_line SET delivered_qty = 0 WHERE delivered_qty IS NULL;
```

---

Script to fix existing timetable lines:

```sql
UPDATE supplychain_timetable t SET invoiced = false
FROM account_invoice i
WHERE t.invoice = i.id AND t.invoiced = true AND i.status_select IN (1, 2);

UPDATE supplychain_timetable t SET invoiced = false, invoice = NULL
FROM account_invoice i
WHERE t.invoice = i.id AND i.status_select = 4;
```

## [8.5.32] (2026-10-30)

### Fixes
#### Base

* Demo data: added the Services product family to the advance payment invoice product so that advance payment invoices can be generated.
* User: adding or removing a team from the user form now updates the team subscription and the team menu entry.

#### Account

* Accounting batch: fixed the cut-off leaving a partial unbalanced move when the prepaid expenses or deferred incomes account is not configured.
* Accounting batch: fixed the 'Accounting cut-off' batch for prepaid expenses and deferred incomes adding the amount of a move line booked on the opposite side (such as a discount line or a credit note line) instead of deducting it.
* Accounting report: fixed the aged balance missing supplier invoices and computing wrong amounts for credit notes, foreign currency invoices and invoices with several terms.
* Invoice: fixed the amount due in company currency that stayed unchanged on a paid foreign-currency advance payment invoice.
* Reconcile: fixed the foreign exchange gap move not being reversed when unreconciling a manual reconcile between foreign currency moves without invoice.
* Fixed asset: fixed accounting moves generated from derogatory lines not linked to the realize fixed asset lines batch.
* PFP delegation: fixed the French translations of the messages displayed when delegating the PFP validator.
* Accounting batch: fixed the analytic amounts on moves generated by the 'Accounting cut-off' batch from a move in foreign currency or from several merged move lines, they now match the amount of the generated move line in company currency.
* Purchase/Sale order line: active analytic accounts without company are now proposed in the analytic distribution lines.
* Invoice: fixed delivery address displaying the billing address on read-only invoices.
* Invoice: fixed foreign exchange difference overstated by 0.01 when an invoice in currency with several invoice terms is paid term by term.
* Demo data: the bill of exchange cashing payment mode now has its accounting configuration (journal and cash account) for the company Axelor.
* Invoice: fixed the advance payments tab not displayed on a ventilated invoice with imputed advance payments.
* Invoice: fixed the reconciliation of an invoice in currency with a payment in company currency, blocked in case of foreign exchange loss and leaving an inconsistent amount due.
* Payment: fixed the error message on a missing foreign exchange gain or loss account, which displayed 'Warning' instead of the company name.
* Demo data: the financial discount accounts of the account configuration are now the accounts 665000 (sale) and 765000 (purchase), which are allowed on the bank journals.
* Payment session: fixed the unbalanced or blocked payment move when a financial discount with VAT is applied.

#### Bank Payment

* Bank reconciliation: fixed a refused reconciliation being saved anyway and the previous move line keeping its reconcile number when reconciling a line again.
* Accounting batch: fixed the partner credit balance reimbursement batch not generating any bank order while reporting 0 anomaly.
* Bank statement: an already imported statement no longer aborts the import of the other statements of the file, it is skipped and traced.
* Bank order: fixed SEPA files generated without a cleaned party name and with a payment label missing its last character or exceeding 140 characters.

#### Contract

* Contract: fixed error when terminating a contract whose current version is not ongoing.

#### Fleet

* Fleet: Fix the French translation of the odometer creation button and tab.
* Fleet: Remove an unused vehicle image action.
* Fleet: fixed an error when creating a new vehicle due to a missing form initialization action.
* Fleet: Fix kilometre selection in mileage records for all languages.
* Fleet: Remove the invalid unit column from the vehicle list.

#### Maintenance

* Maintenance order: fixed the print button on each line of the maintenance order list having no effect.

#### Purchase

* Purchase order line: fixed the replace type price list price not applied to the unit price when the discount is included in the unit price.

#### Quality

* Quality improvement: fixed the decision distribution generated file missing its extension and ignoring the printing template file name script.

#### Sale

* Opportunity: the quotation generated from an opportunity now gets the default comments of the customer, as a quotation created directly.
* Sale order: fixed removing the global discount not resetting the discounts on sale order lines.

#### Stock

* Stock move: disabling the filter on available products is now taken into account on the lines already added.

#### Supply Chain

* Stock move line: fixed unit price conversion error when the unit conversion uses a formula.
* Purchase: Prevent duplicate supplier invoicing between purchase orders and receipts.
* Interco: fixed the tax on quotation and purchase order lines generated from an intercompany order, which copied the tax of the source order instead of the sale or purchase tax of the company.
* Sale order: fixed the shipping cost line whose unit price was reset to the product price whenever the order lines changed, leaving the line inconsistent. The price is now kept, unless pricing scales are enabled with a freight carrier mode, in which case the line is fully recomputed and the user is notified.
* Stock move: fixed purchase receipts not realized during demo data import.
* Sale order: the shipping cost is now deducted from the gross margin, and the margin rate and markup are recomputed accordingly.

#### Talent

* Appraisal: fixed appraisal marked as sent even when no email was actually sent.
* Training session: duplicating a session now resets its status to Planned and its registrations to Requested.

#### Intervention

* Intervention: fixed the question order of a survey range holding more than twenty questions.


### Developer

#### Account

`AccountingCutOffServiceImpl#recomputeAnalyticPercentage(MoveLine)` has been removed and replaced by
`AccountingCutOffServiceImpl#addSignedAmountToCutOffMoveLine(MoveLine, BigDecimal, BigDecimal)`.
The analytic move lines of a generated cut-off move line are now computed from the netted amount of the line.

---

Added ReconcileInvoiceTermComputationService as parameter for ForeignExchangeGapServiceImpl's constructor

---

The following protected methods were removed from `PaymentSessionValidateServiceImpl`, as the
financial discount VAT lines are already generated by `MoveLineFinancialDiscountService`:

- `generateTaxMoveLines(Map)`.
- `extractTaxLinesFromFinancialDiscountLines(Move)`.
- `applyTaxes(Map)`.

Implementations overriding these methods must remove their overrides.

#### Bank Payment

- Added `checkMultipleMoveLineReconciliation(BankReconciliation)` to `BankReconciliationService`.
- Added `BankReconciliationService` as a constructor parameter of `BankReconciliationReconciliationServiceImpl`.
- Added `BankReconciliationLineUnreconciliationService` as a constructor parameter of
  `BankReconciliationLineServiceImpl`.
- `BankReconciliationLineService.reconcileBRLAndMoveLine` now unreconciles the line's previous move line.
- Removed `action-bank-reconciliation-method-check-multiple-move-line` from the action-group
  `action-group-bank-reconciliation-reconcile`.

---

BankStatementImportCheckServiceImpl: added the BankStatementDateService and TraceBackRepository constructor parameters.
BankStatementImportCheckServiceImpl: removed the isAlreadyImported(BankStatement, BankDetails, boolean) method, replaced by removeAlreadyImportedStatements(BankStatement, BankDetails).
BankStatementImportCheckServiceImpl: removed the bankStatementLineAlreadyExists(List<BankStatementLine>) method, replaced by isAlreadyImportedStatement(List<BankStatementLine>) which also compares the initial and final balance amounts.
BankStatementImportCheckService: added countSkippedStatements(BankStatement, ZonedDateTime).
BankStatementLineDeleteService: added deleteBankStatementLines(List<BankStatementLine>).

#### Fleet

```sql
DELETE FROM meta_action WHERE name = 'action-method-set-image-in-vehicle';
```

#### Sale

Added SaleOrderLineComputeService as parameter in SaleOrderGlobalDiscountServiceImpl's constructor

#### Supply Chain

The following service interfaces have new methods:

- `PurchaseOrderInvoiceService#checkInvoiceLineQuantities(Invoice)`.
- `StockMoveInvoiceService#updatePurchaseOrderStockMoveInvoicing(PurchaseOrder)`.

The following service constructors have new injected parameters:

- `PurchaseOrderInvoiceServiceImpl`, `PurchaseOrderInvoiceContractServiceImpl`, and `PurchaseOrderInvoiceBudgetServiceImpl`: `UnitConversionService` and `AppBaseService`.
- `StockMoveInvoiceServiceImpl` and `StockMoveInvoiceBudgetServiceImpl`: `StockMoveRepository`.
- `StockMoveMultiInvoiceServiceImpl`: `PurchaseOrderInvoiceService`.

Custom implementations must implement the new interface methods. Implementations extending the
listed classes must also accept and forward the new constructor parameters.

---

`ShippingAbstractService#updateLineAndComputeOrder(ShippableOrder, Product)` now returns a `String`
(a message to display, or `null`) instead of `void`. Classes overriding it must update their signature.

#### Talent

AppraisalService:
- send(Appraisal): now throws AxelorException when no message template is configured for appraisals; the appraisal is only set to sent when the email is actually sent.
- createAppraisals(Appraisal, Set<Employee>, Boolean): now throws AxelorException.

## [8.5.31] (2026-10-20)

### Fixes
#### Account

* Partner: fixed an error when deleting an invoicing/payment situation holding an active SEPA mandate (UMR).
* Accounting export: fixed journal selection not being restricted to active journals of the export company.

#### Contract

* Contract: fixed missing cut-off dates on invoice lines generated from consumption and additional benefit lines.

#### Human Resource

* Timesheet line: fixed time logged from a project or a task being proposed on the timesheet of the project's assigned user instead of the connected user.

#### Production

* Sale order: fixed slow confirmation when automatic production order generation is disabled.
* Sale order: fixed an error when confirming an order with several lines to produce while automatic planning of generated manufacturing orders is enabled.

#### Sale

* Sale order: improved performance when computing quotations with the standard line display, while keeping the global discount correctly applied to the lines.
* Sale order: the discount columns of the line grid can now be hidden by a view extension or a grid customization.

#### Stock

* Stock move: fixed negative stock error on non stock managed products with a tracking number.
* Stock location: fixed an SQL error preventing stock locations from being displayed or created and blocking sale quotations, invoices and contracts using them. The stock location value no longer includes the sub-locations, as before 8.5.30.

#### Supply Chain

* Sale order line: fixed the form being marked as modified as soon as it is opened.
* Accounting batch: fixed customer and supplier returns being selected by the forecasted supplier/customer invoices cut-off batches.
* Sale order / Purchase order: fixed analytic distribution amounts staying at zero when selecting a product with a default analytic distribution template.


### Developer

#### Production

SaleOrderConfirmProductionServiceImpl: the ProductionOrderSaleOrderService constructor parameter is now a Provider<ProductionOrderSaleOrderService>.
ProductionOrderSaleOrderMOGenerationServiceImpl: removed the unused ManufOrderService constructor parameter.

#### Sale

SaleOrderGlobalDiscountServiceImpl's constructor now takes a SaleOrderLineComputeService parameter.
Added resetGlobalDiscount(SaleOrder) to SaleOrderGlobalDiscountService: it resets the global discount on the lines and recomputes the sale order.

#### Stock

The changes of 8.5.30 for the valuation of stock locations with their sub-locations have been reverted: the formula of `StockLocation.stockLocationValue` used a recursive query not supported by Hibernate 5.

The following elements have been removed:
- the method `StockLocationLineService.getStockLocationLineValue(Long)`;
- the transient field `stockLocationLineValue` of `StockLocationLine`;
- the grid `stock-location-line-grouped-by-location-grid` and its extension `stock-location-line-grouped-by-location-supplychain-grid`;
- the actions `action-location-view-location-content-grouped-by-location` and `action-stock-location-attrs-set-has-sub-location`;
- in `stock-location-form`, the `onLoad` action, the panel-dashlet `groupedStockLocationLinesPanel` and the field `$hasSubLocation`.

#### Supply Chain

The analytic axis accounts of sale and purchase order lines are now filled when the analytic
distribution is computed instead of on form load. Existing lines with analytic move lines but empty
axis accounts keep them empty, and so do the invoice lines generated from them. The following script
fills the axis accounts of these lines, using the same rule as the application (an axis gets its
analytic account only when it has a single analytic move line at 100%). Please check data before
applying.

```sql
WITH RECURSIVE sol_company AS (
  SELECT sol.id, so.company
  FROM sale_sale_order_line sol
  JOIN sale_sale_order so ON so.id = sol.sale_order
  UNION ALL
  SELECT child.id, parent.company
  FROM sale_sale_order_line child
  JOIN sol_company parent ON parent.id = child.parent_sale_order_line
  WHERE child.sale_order IS NULL
),
axis_account AS (
  SELECT aml.sale_order_line AS line_id, abc.sequence, MIN(aml.analytic_account) AS analytic_account
  FROM account_analytic_move_line aml
  JOIN sol_company sc ON sc.id = aml.sale_order_line
  JOIN account_account_config ac ON ac.company = sc.company
  JOIN account_analytic_axis_by_company abc
    ON abc.account_config = ac.id AND abc.analytic_axis = aml.analytic_axis
  GROUP BY aml.sale_order_line, abc.sequence
  HAVING COUNT(*) = 1 AND MIN(aml.percentage) = 100
)
UPDATE sale_sale_order_line sol
SET axis1analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 1),
    axis2analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 2),
    axis3analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 3),
    axis4analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 4),
    axis5analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = sol.id AND aa.sequence = 5)
WHERE sol.id IN (SELECT line_id FROM axis_account)
  AND sol.axis1analytic_account IS NULL
  AND sol.axis2analytic_account IS NULL
  AND sol.axis3analytic_account IS NULL
  AND sol.axis4analytic_account IS NULL
  AND sol.axis5analytic_account IS NULL;

WITH axis_account AS (
  SELECT aml.purchase_order_line AS line_id, abc.sequence, MIN(aml.analytic_account) AS analytic_account
  FROM account_analytic_move_line aml
  JOIN purchase_purchase_order_line pol ON pol.id = aml.purchase_order_line
  JOIN purchase_purchase_order po ON po.id = pol.purchase_order
  JOIN account_account_config ac ON ac.company = po.company
  JOIN account_analytic_axis_by_company abc
    ON abc.account_config = ac.id AND abc.analytic_axis = aml.analytic_axis
  GROUP BY aml.purchase_order_line, abc.sequence
  HAVING COUNT(*) = 1 AND MIN(aml.percentage) = 100
)
UPDATE purchase_purchase_order_line pol
SET axis1analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 1),
    axis2analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 2),
    axis3analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 3),
    axis4analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 4),
    axis5analytic_account = (SELECT aa.analytic_account FROM axis_account aa WHERE aa.line_id = pol.id AND aa.sequence = 5)
WHERE pol.id IN (SELECT line_id FROM axis_account)
  AND pol.axis1analytic_account IS NULL
  AND pol.axis2analytic_account IS NULL
  AND pol.axis3analytic_account IS NULL
  AND pol.axis4analytic_account IS NULL
  AND pol.axis5analytic_account IS NULL;
```

---

Added updateAnalyticMoveLineAmounts(AnalyticLineModel) to AnalyticLineModelService.
PurchaseOrderLineServiceSupplyChainImpl.compute(PurchaseOrderLine, PurchaseOrder) and SaleOrderLineComputeSupplychainServiceImpl.computeValues(SaleOrder, SaleOrderLine) now call it after computing the totals.

## [8.5.30] (2026-10-16)

### Fixes
#### Base

* Weekly planning: fixed the impossibility to recreate a deleted day and prevented saving a planning with the same day twice.
* Product: fixed the manual cost price being reset to 0 when changing the shipping coefficient or the units.

#### Account

* Fiscal year: fixed the closure giving no feedback when some daybook moves could not be validated; the moves with anomalies are now displayed and the fiscal year is not closed.
* Reconcile: fixed amounts paid on move lines being reduced twice when unreconciling an already canceled reconcile.
* Invoice: fixed the generate credit note button missing on a validated advance payment invoice.
* Invoice: added delivery date field on invoice and invoice line.
* Invoice: fixed refunds not being deducted in the invoice dashboard charts and in the Purchase Invoices Details report, whose chart now sums the amounts and applies the turnover type filter.
* Invoice: added the delivery date to the invoice printing, at header level and as a line column.
* Invoice term: fixed bank details wrongly required on an incoming Transfer payment mode.
* Accounting report: fixed the detail block of the VAT statement on amount received merging tax lines with the same amount.
* Invoice: fixed partner bank details wrongly required on a supplier refund paid by incoming transfer.
* Invoice: fixed supplier invoices that could be ventilated without a supplier invoice number when ventilation is skipped.
* Invoice: fixed misleading error message when generating an invoice for a tax whose line accounting account does not allow tax on move lines.
* Accounting batch: fixed credit transfer reimbursement batch failing from the second partner.
* Move line: added a warning when reconciling two move lines of different partners and fixed the accounting situation of the partner on the credit line not being updated.
* Invoice: fixed a reconcile residual counted as a payment, making a foreign currency invoice appear overpaid in its own currency.
* Reimbursement: fixed the negative amount to reimburse preventing the reimbursement export batch from processing reimbursements.
* Fixed asset: fixed the depreciation settings update failing with 'Row was updated or deleted by another transaction' on a depreciation line.
* Invoice: fixed a foreign currency credit note imputed on an invoice at another rate remaining partially due in its currency although fully reconciled.
* Invoice payment: prevented cancelling a foreign exchange gain or loss payment on its own.
* Invoice: fixed advance payment labels, button and tab displayed on a standard credit note.
* Invoice payment: fixed payments allocated to terms awaiting PFP validation and reconciliations exceeding the approved balance.
* Reconcile: fixed the missing partner on the misc. operation lines generated when reconciling move lines on compatible accounts.
* Reconcile: fixed the foreign exchange gap move being reversed twice when unreconciling a foreign currency payment.

#### Bank Payment

* Bank statement: hardened the CAMT.053 file import against XML external entities (XXE).
* Bank reconciliation: fixed matching not verifying the debit/credit direction between the statement line and the move line (manual and automatic).

#### Budget

* Invoice: fixed budget checks not being performed on validation when ventilation is skipped.

#### Maintenance

* Maintenance request: fill the maintenance task with the procedure of the equipment maintenance.

#### Production

* MRP: fixed needs and proposals generated after the end date from manufacturing orders planned beyond it.

#### Purchase

* Purchase order line: fixed manually entered unit price being overwritten on quantity change when no supplier catalog exists.

#### Sale

* Sale: fixed a quotation line disappearing and a valid quantity being flagged invalid in the confirm/split-order popup.
* Configurator: fixed the script check accepting a non-numeric text for a decimal field.
* Sale order: fixed the slow order confirmation pop-up with split quotations and large price lists.
* Configurator: fixed quantity not recalculated when regenerating a sale order line.

#### Stock

* Stock move: fixed cancellation being allowed while a linked reversion is still planned or realized.
* Stock location: fixed the stock location value ignoring the sub-locations, and grouped the location content by stock location with a value column and subtotals.
* Stock: fixed zero weighted average price on stocked products in demo data and kept the product's global average price up to date when average price is a company-specific field.
* Stock move: fixed the destination stock location remaining editable on internal moves with lines when stock locations are managed on lines.

#### Supply Chain

* Purchase order: fixed payment mode and payment condition not carried over to the invoice when invoicing receptions, and lost when merging purchase orders.
* Purchase order: fixed unwanted draft purchase order created when generating an invoice from an incoming stock move.
* Stock details: displayed the estimated date in the consumed and missing manufacturing order quantity lists.
* Sale order: fixed the error on save when the shipment mode is set before the first save, and the shipping cost line is now removed when the shipment mode is emptied.
* Demo data: fixed an error preventing the receipt of finished purchase orders during the demo data import.
* Sale order: when 'Terminate sale order on delivery' is enabled, a completed order now goes back to Confirmed once it is no longer fully delivered (delivery note cancelled or return realized).
* Fixed asset: fixed fixed assets generated from a supplier invoice created from a reception all getting the same tracking number.


### Developer

#### Account

YearServiceAccountImpl constructor takes new PeriodServiceAccount and PeriodRepository
parameters and exposes getClosureAnomalies(Year), returning the ids of the moves that could
not be validated and the anomaly count. closeYear is skipped when at least one move could not
be validated.

---

-- Script
```sql
ALTER TABLE account_invoice
  ADD COLUMN IF NOT EXISTS delivery_date DATE;

ALTER TABLE account_invoice_line
  ADD COLUMN IF NOT EXISTS delivery_date DATE;
```

---

The computed field Reimbursement.amountToReimburse is now the sum of the absolute remaining
amounts of the overpayment lines. Existing installations should run the following migration
script to recompute the reimbursements which are not reimbursed yet:

```sql
UPDATE account_reimbursement reimbursement
    SET amount_to_reimburse = COALESCE(
        (SELECT SUM(ABS(move_line.amount_remaining))
         FROM account_reimbursement_move_line_set reimbursement_move_line
         JOIN account_move_line move_line ON move_line.id = reimbursement_move_line.move_line_set
         WHERE reimbursement_move_line.account_reimbursement = reimbursement.id), 0)
    WHERE reimbursement.status_select IN (1, 2, 3);
```

---

Added InvoiceTermPfpToolService as the last constructor parameter of
ReconcileInvoiceTermComputationServiceImpl and
ReconcileInvoiceTermComputationBudgetServiceImpl.
Custom subclasses must inject and forward this dependency.

Renamed the protected isPfpOrderApplicable(Invoice, Move) method to
isPfpCheckApplicable(Invoice, Move). Custom overrides must update accordingly.

#### Sale

SaleOrderSplitDummyServiceImpl's constructor no longer takes a SaleOrderLineRepository
parameter.

---

ConfiguratorSaleOrderLineService.regenerateSaleOrderLine and generateSaleOrderLine now take a BigDecimal qty parameter instead of reusing the quantity of the replaced sale order line.

#### Stock

Added checkReversionStatus(StockMove) to StockMoveService, called from StockMoveServiceImpl.cancel(StockMove).
action-group-stock-stockmove-cancel-click now calls action-stock-move-method-check-reversion-status before the cancel wizard.

## [8.5.29] (2026-10-01)

### Fixes
#### Base

* Job: fixed scheduled jobs running on the default tenant instead of their own tenant in multi-tenant mode.
* Schedules: add help explaining the Quartz cron syntax.
* File: added the missing French translation of the record date field.
* Sequence: fixed duplicate key error when planning a manufacturing order and a released sequence reservation held a number already committed to another entity.

#### Account

* Invoice: fixed removing the global discount not resetting the discounts on invoice lines.
* Invoice: fixed missing foreign exchange gap and wrong amount due when an invoice in currency is settled by a move in company currency.
* Invoice: fixed foreign exchange difference understated by 0.01 leaving a reconcile difference on a fully paid invoice in currency.
* Analytic review: fixed the analytic move lines dashlet not being refreshed after a reverse, which allowed the same lines to be reversed several times.
* Accounting batch: fixed the cut-off batch failing on a move carrying an analytic revision, the generated cut-off move now keeps the revised analytic distribution.
* Partner: fixed tracking of the out payment condition field, which was not historized on update.
* Invoice term: fixed an error preventing PFP validation when invoice generation from stock moves is enabled.
* PFP: fixed the invoice PFP status not being refreshed and the balance invoice term not being created after a partial invoice term validation.
* Move: fixed a crash on validation when a move line account has no account type.
* Invoice payment: fixed unbalanced payment move when paying an invoice with a financial discount after changing the payment date, the amount or the discount option.
* Invoicing: fixed the ambiguous French translation of the invoice terms and payment schedules menus.
* Partner: fixed 'Error while committing the transaction' error when deleting a partner holding a SEPA mandate (UMR), and added a confirmation before such a deletion.
* Invoice: the generate credit note button is now displayed only on ventilated invoices.
* Invoice: fixed wrong invoice term amount remaining after cancelling a payment on an invoice in currency.

#### Bank Payment

* Bank order: mapped the SEPA structured postal address in the bank order file exports.
* Bank order: added the pain.001.001.09 SEPA credit transfer export.
* Bank order: added the pain.008.001.08 direct debit export (SDD CORE and SDD BtoB).

#### Cash Management

* Forecast recap: fixed the salary flow type failing with a ClassCastException.
* Opportunity: fixed the bank details always taken from the company default, ignoring the partner accounting configuration.

#### Helpdesk

* Ticket: added a maximum length on the subject to display a clear error message instead of a database error.

#### Production

* Sale order: display the reason why no production order could be generated for each sale order line.
* Sale order: fixed the quantity left to produce, which counted produced stock move lines whatever the stock move status.
* Manufacturing order: fixed manuf-order-invoicing-project-grid view still referencing the removed productionOrder field.
* Sale order: fixed production blocking warnings being displayed when only unblocked lines are selected.
* Production: fixed virtual stock location used on partial finish of an outsourced manufacturing order.

#### Project

* Project: aligned the My tasks to do and My tasks due dashlets on the task due date.

#### Sale

* Sale order: fixed 'Edit order' button not switching the form into edit mode when the order is opened in read mode.

#### Supply Chain

* Product stock details: fixed the status column on manufacturing order lists, which always showed the stock move status.
* Stock details by product: fixed error when clicking on 'See projected stock' button.
* Logistical form: fixed stock moves not all realized when the form is collected.


### Developer

#### Account

ForeignExchangeGapToolService: added isMultiCurrency(MoveLine) and getCurrencyRate(MoveLine, MoveLine); isGain and getInvoicePaymentType now throw AxelorException.
ForeignExchangeGapServiceImpl: getCurrencyAmountRemaining now takes the other move line and throws AxelorException.

---

Added `getEffectiveAnalyticMoveLines(List<AnalyticMoveLine>)` to `AnalyticMoveLineService` and an overload
`copyAnalyticMoveLines(AnalyticLine, List<AnalyticMoveLine>, AnalyticLine, BigDecimal)` to
`AnalyticLineComputeService`; the existing three-parameter method delegates to it and is unchanged.

---

-- migration script
```sql
DELETE FROM meta_action WHERE name = 'action-invoice-term-attrs-set-initial-pfp-amount-and-from-invoice-term';
```
---

Added InvoicingPaymentSituationService#clearActiveUmr, called by
PartnerAccountRepository#remove before the partner is deleted, and
InvoicingPaymentSituationService#getPartnerWithActiveUmrList, used by
PartnerController#checkActiveUmrBeforeDelete.

The partner, customer and supplier forms and grids now declare the onDelete
action `action-partner-method-check-active-umr-before-delete`.

PartnerAccountRepository constructor now takes an additional
InvoicingPaymentSituationService parameter.

#### Bank Payment

New field BankOrderFileFormat.addressFormatSelect (none, structured or hybrid), set to
structured on the pain.001.001.09 and pain.008.001.08 formats in the init data.

Existing installations must run the following migration script, which adds the column, sets it
to none on existing file formats and to structured on the pain.001.001.09 and pain.008.001.08
formats, which are created when missing:

```sql
ALTER TABLE bankpayment_bank_order_file_format
    ADD COLUMN IF NOT EXISTS address_format_select varchar(255);

UPDATE bankpayment_bank_order_file_format
    SET address_format_select = 'none'
    WHERE address_format_select IS NULL;

INSERT INTO bankpayment_bank_order_file_format
    (id, version, created_on, import_id, order_file_format_select, order_type_select, currency,
     name, description, file_generation_supported, bank_details_type_select, address_format_select)
SELECT nextval('bankpayment_bank_order_file_format_seq'), 0, now(), v.import_id, v.format,
       v.order_type, (SELECT id FROM base_currency WHERE code = 'EUR'), v.name, v.description,
       true, v.bank_details_type, 'structured'
FROM (VALUES
        ('36', 'pain.001.001.09.sct', 1, 'pain.001.001.09.sct - Virement SEPA',
         'Remise de virement SEPA - Version 9', '1'),
        ('37', 'pain.008.001.08.sbb', 2, 'pain.008.001.08.sbb - SDD BtoB',
         'Remise de SDD BtoB', NULL),
        ('38', 'pain.008.001.08.sdd', 2, 'pain.008.001.08.sdd - SDD CORE',
         'Remise de SDD CORE', NULL)
     ) AS v(import_id, format, order_type, name, description, bank_details_type)
WHERE NOT EXISTS (SELECT 1 FROM bankpayment_bank_order_file_format f
                  WHERE f.order_file_format_select = v.format);

UPDATE bankpayment_bank_order_file_format
    SET address_format_select = 'structured'
    WHERE order_file_format_select IN
        ('pain.001.001.09.sct', 'pain.008.001.08.sbb', 'pain.008.001.08.sdd');
```

#### Cash Management

-- migration script
```sql
DELETE FROM meta_action WHERE name = 'action-opportunity-record-set-bank-details';
```

#### Production

Added ProductionOrderSaleOrderMOGenerationService and StockLocationLineFetchService as parameter in ProductionOrderSaleOrderServiceImpl's constructor

---

Changed `SaleOrderBlockingProductionService#hasOnGoingBlocking(SaleOrder)` to
`hasOnGoingBlocking(SaleOrder, List<SaleOrderLine>)`.
Custom callers and overrides must update their signatures. Pass an empty list
to check the whole order; a nonempty list restricts the check to those lines.

## [8.5.28] (2026-09-17)

### Fixes
#### Base

* ABC Analysis: fixed cumulated percentages never reaching 100% when a product has more than ten order lines.
* PDF signature: fixed signed PDF losing its business file name on invoices and expense proofs.
* Partner: fixed VAT number computed from Sirene API losing leading zeros of the key and the SIREN.

#### Account

* Payment session: fixed the move lines generated on the cash account that could not be reconciled because their amount reconciled was pre-filled at creation.
* Analytic distribution template: fixed error on first save when the template has no distribution line.
* Invoice: fixed overstated foreign exchange difference when a payment does not fully cover an invoice in currency.
* Account: fixed reversal distribution percentages resetting to 100% when duplicating an analytic revision.
* Account: fixed 'Analytic distribution authorized' that could no longer be unchecked once an analytic distribution template had been set.

#### Bank Payment

* Bank reconciliation: fill in the partner and account of the reconciliation line from the generated or reconciled move.
* Bank payment: fixed the accounting voucher of moves generated by bank reconciliation validation, which contained " - null" instead of the reconciliation label, and made the value discriminant per statement line so duplicate detection no longer blocks validation.
* Bank reconciliation: fixed analytic distribution template not filtered by company in the reconciliation lines grid.
* Bank reconciliation: fixed bank statements reconciled through the include other bank statements option staying in the bank statement selection list, and unreconciled bank statements not coming back into it.

#### Budget

* Move: fixed the display of the compute budget distribution button on imported moves.
* Global budget: fixed the duplication of a global budget or a budget level that ended with an error while the copy was still created.

#### Marketing

* Marketing: fixed Template configuration menu creating Emailing type templates that were hidden by its own Email filter.

#### Production

* Production: fixed empty stock moves being generated after reducing a manufacturing order quantity.
* Production: sub manufacturing orders are now sized from the parent manufacturing order quantity to produce.
* Production: fixed stock moves generated for residual products when partially finishing a manufacturing order, and removed residual products from the products to produce list.

#### Project

* Project: fixed the French error message shown when the company has no project sequence.
* Project: copying a project now also copies its tasks, keeping the parent task hierarchy.

#### Purchase

* Purchase order line: fixed unit price being recomputed and overwritten when the line form is loaded.
* Purchase order: allowed modifying product, unit, tax and discount of a validated order line in edit mode, as for sale orders.

#### Quality

* Control entry: kept the link to the original record when selecting a control plan.

#### Sale

* Sale: fixed configurator edition setting (enableConfiguratorEdition) not being enforced when editing a configurator from a sale order line.
* Sale order: fixed adding a pack when a price list line replaces the unit price with a fixed amount.
* Sale order/Purchase order: fixed order lines not being archived when the order is archived.
* Sale order: fixed line number display in sale order report based on sale config.
* Sale order: fixed discount amount increasing on every qty change when the sale order is in A.T.I. but not the product.

#### Stock

* Stock move: fixed automatic tracking number selection (FIFO/LIFO) assigning the same tracking number to multiple delivery order lines, blocking the delivery.
* Stock: fixed the average price of the destination location being divided by the unit conversion coefficient when a stock move line is entered in a unit other than the product stock unit.
* Stock move: fixed incorrect stock being created at the source location when planning a move with a tracking number that has no stock there.
* Inventory line: fixed issue of the saved real quantity differs from the displayed quantity and exceeds the configured decimal precision.
* Demo data: fixed inventory lines rejected on import, leaving products sold without initial stock.
* Inventory: fixed wrong stock update when the product unit differs from the stock location line unit.
* Stock: fixed archived planned stock move lines not being deleted when a planned stock move is cancelled.

#### Supply Chain

* Stock move: fixed incorrect unit price on delivery lines when the sale order is in ATI.
* Sale order: added missing French translations for the estimated packagings panel, its helper and the manufacturing orders panel.


### Developer

#### Account

Move lines already generated by a payment session on accounts not used for partner balance keep a
wrong amount reconciled and stay non-reconcilable. The following script recomputes their amount
reconciled from their confirmed reconciles and realigns their remaining amount. Please check data
before applying.

```sql
WITH recomputed AS (
  SELECT ml.id,
         ml.debit,
         ml.credit,
         COALESCE(a.reconcile_ok, FALSE) AS reconcile_ok,
         COALESCE((SELECT SUM(r.amount)
                   FROM account_reconcile r
                   WHERE r.status_select = 2 -- STATUS_CONFIRMED
                     AND (r.debit_move_line = ml.id OR r.credit_move_line = ml.id)), 0) AS amount_paid
  FROM account_move_line ml
  JOIN account_move m ON m.id = ml.move
  JOIN account_account a ON a.id = ml.account
  WHERE m.payment_session IS NOT NULL
    AND COALESCE(a.use_for_partner_balance, FALSE) = FALSE
)
UPDATE account_move_line ml
SET amount_paid = rc.amount_paid,
    amount_remaining = CASE
      WHEN NOT rc.reconcile_ok THEN 0
      WHEN rc.credit > 0 THEN (rc.credit - rc.amount_paid) * -1
      WHEN rc.debit > 0 THEN rc.debit - rc.amount_paid
      ELSE 0
    END
FROM recomputed rc
WHERE rc.id = ml.id;
```

#### Bank Payment

Added the BankStatementValidateService as parameter in the BankReconciliationLineUnreconciliationServiceImpl's constructor

#### Production

Added ManufOrderPlanStockMoveService#createAndPlanToProduceStockMove, creating the produced stock move without lines,
as the existing createAndPlanToConsumeStockMove does for the consumed one.

---

ProductionOrderSaleOrderMOGenerationService, SaleOrderLineMOGenerationService and SaleOrderLineMOGenerationSingleLineService: `generateManufOrders()` signature updated — removed the `BigDecimal grossQtyRequested` parameter.

---

Added ManufOrderCreateStockMoveLineService#createNewResidualStockMoveLineList(ManufOrder, BigDecimal)
and ManufOrderPlanStockMoveService#createAndPlanResidualStockMove(ManufOrder).
Changed CostSheetServiceImpl#computeRealResidualProduct(ManufOrder) to
computeRealResidualProduct(ManufOrder, Set<Long>).
Added ManufOrderResidualProductService#getResidualProdProductList(ManufOrder): residual products
are now derived from the bill of material instead of being stored in
ManufOrder#toProduceProdProductList.
Run the following query to remove the residual products stored in the products to produce list of
manufacturing orders created before this version:

```sql
DELETE FROM production_prod_product pp
WHERE pp.to_produce_manuf_order IS NOT NULL
  AND EXISTS (
    SELECT 1
    FROM production_manuf_order mo
    JOIN production_prod_residual_product prp ON prp.bill_of_material = mo.bill_of_material
    JOIN base_product p ON p.id = pp.product
    WHERE mo.id = pp.to_produce_manuf_order
      AND (prp.product = p.id OR prp.product = p.parent_product)
  );
```

#### Project

Copying a project no longer returns the tasks in the copy: `ProjectManagementRepository.copy`
only sets the new transient field `Project.copiedFromProject`, and the tasks are copied on the
first save of the copy by the new `ProjectTaskCopyService`, bound in `ProjectModule`.

Consequences for custom modules:

- a Project form view used to duplicate a project must keep the `copiedFromProject` field
  (added hidden in `project-form`), and a client building its own save payload has to send it
  back, otherwise the copy is saved without any task;
- the copied tasks are unlinked from the source project: parent task, recurrence chain and
  dependency sets are remapped on the copies, ticket number and active sprint are reset;
- the `Tasks` panel of `project-form` is now hidden until the project is saved.

#### Sale

ConfiguratorCheckServiceImpl now has an explicit constructor requiring AppSaleService, removing
its implicit no-arg constructor. Any custom module extending ConfiguratorCheckServiceImpl (or
its axelor-supplychain/axelor-production subclasses) and calling super() with the old signature
must update its constructor to accept and forward AppSaleService.

#### Stock

StockMoveLineService#fillRealizeWapPrice now throws AxelorException. Custom overrides and callers
must be updated, and BatchProcessorHelper call sites need the two-argument type witness
(.<StockMoveLine, AxelorException>forEachByQuery).

---

Added AppBaseService as parameter in InventoryLineServiceImpl's constructor

---

Service constructor and method signature changes to apply in custom modules:

- Constructor parameter added, as the last parameter: InventoryValidateServiceImpl and
  InventoryStockLocationUpdateServiceImpl now take a StockLocationLineService.

- Methods added to StockLocationLineService:
  BigDecimal convertToProductUnit(StockLocationLine, BigDecimal) and
  BigDecimal convertFromProductUnit(StockLocationLine, BigDecimal), converting a value between
  the unit of a stock location line and the unit of its product.

- Method added to InventoryLineService:
  BigDecimal getCurrentQtyInProductUnit(StockLocationLine).

- Interface methods now declaring throws AxelorException:
  InventoryLineService.updateInventoryLine(InventoryLine, Inventory),
  InventoryLineService.getCurrentQty(StockLocation, Product),
  InventoryStockLocationUpdateService.storeLastInventoryData(Inventory),
  StockCorrectionService.fillDefaultValues(StockLocationLine),
  StockCorrectionService.fillDeafultQtys(StockCorrection),
  StockCorrectionService.getDefaultQtys(StockLocationLine, Map).

- Protected methods now declaring throws AxelorException, to update in overriding classes:
  InventoryService.updateCurrentQty(InventoryLine),
  InventoryValidateServiceImpl.getAvgPrice(StockLocationLine),
  InventoryStockLocationUpdateServiceImpl.processPage(Inventory, List, List, List),
  InventoryStockLocationUpdateServiceImpl.updateTrackedLines(Inventory, List, Map, Long),
  InventoryStockLocationUpdateServiceImpl.updateLine(Inventory, List, StockLocationLine, BigDecimal),
  StockCorrectionServiceImpl.getProductBaseQty(StockCorrection).

---

Planned stock move lines orphaned by past cancellations are not removed by the fix.
Check the count before deleting, and do not drop the planned_stock_move rows of moves
that are still planned.

```sql
SELECT count(*) FROM stock_stock_move_line sml
  JOIN stock_stock_move sm ON sm.id = sml.planned_stock_move
 WHERE sml.archived = true AND sml.stock_move IS NULL AND sm.status_select = 4;

DELETE FROM stock_stock_move_line sml
 USING stock_stock_move sm
 WHERE sm.id = sml.planned_stock_move
   AND sml.archived = true AND sml.stock_move IS NULL AND sm.status_select = 4;
```

#### Supply Chain

Added TaxService parameter to StockMoveLineServiceSupplychainImpl constructor

## [8.5.27] (2026-09-03)

### Fixes
#### Base

* Research request: fixed the Search button staying disabled when only a date criterion is set.
* Fix separate-thread controller tool discarding the callable result, preventing the global budget export file from being downloaded

#### Account

* Payment session: fixed the amount imputed on the invoice move line when a credit note partially compensates an invoice.
* Account config: fixed wrong factor partner configured in demo data.
* Accounting report type: added missing export accounting report types in GBR localization.
* Accounting report: fixed move line with partial lettering not displayed in 'Partner general ledger'.
* Analytic move line: fixed the reverse analytic line losing its negative sign when the analytic distribution is recomputed, which doubled the distributed amount.
* Accounting batch: fixed the cut off batch generated move lines being grouped by account only, ignoring the analytic distribution.

#### Bank Payment

* Bank reconciliation: fixed the move line selector and the reconcile dashlet offering move lines of both directions instead of only the opposite direction of the statement line.

#### Budget

* Budget distribution: fixed 'Amount is invalid' error when consulting the budget imputation of a move generated from a supplier refund.

#### CRM

* Lead: fixed status, linked partner and 'Converted' indicator being copied when duplicating a converted lead.

#### Production

* Cost sheet: fixed indirect costs still being computed when cost sheet group management is disabled, and the indirect line showing the cost sheet group code and name in swapped fields.
* Manufacturing order: fixed the outsourcing declaration pop-up displaying no component when consumed products are managed on phases.
* Manuf order: fixed manuf order planning to take into account machine's planning too.
* Manufacturing order: fixed partial-production unit cost and produced ratio being computed against the wrong quantity, including tracking-number reserve lines and per-piece human resource cost.

#### Stock

* Stock: fixed average price precision loss when updating a stock location after changing the product's stock unit.
* Stock: fixed timeout when printing a stock location with large quantities in stock.
* Stock move: fixed real quantity, net mass and quantity remaining to package not correctly filled on backorder lines generated from a partially realized stock move.

#### Supply Chain

* Purchase order: fixed 'Cancel receipt' not cancelling realized receipts, and handled re-validating a previously cancelled receipt.
* Stock move: fixed error when processing a delivery note generated from a sale order for service products without a stock unit.


### Developer

#### Bank Payment

Changed the BankReconciliationDomainService.createDomainForMoveLine to use a BankReconciliationLine instead of a BankReconciliation

#### Production

Added MachineService as parameter of the OperationOrderPlanningInfiniteCapacityServiceImpl's constructor

## [8.5.26] (2026-08-20)

### Fixes
#### Base

* Product: fixed product demo data issue which was showing company specific details after saving it.
* Address: remove geocoding call from repository save to prevent latency and failures on bulk/API saves, reuse HTTP client for map geocoding calls, and cache repeated geocoding lookups.

#### Account

* Invoice: fixed tax discrepancy error during invoice ventilation caused by inconsistent rounding between the per-line and aggregate tax calculations used in the move's tax consistency check.

#### Production

* Production: fixed incorrect component requirements in MRP calculations for bills of materials producing multiple units.
* Production: fixed a manufacturing order generating new tracking numbers instead of reusing the original ones after a produced stock move line was manually deleted.

#### Purchase

* Purchase order: fixed unit price not reset to the product default purchase price when the ordered quantity is outside the supplier catalog quantity range.

#### Sale

* Sale order: fixed sale order blocking control is not being checked on order confirmation.

#### Supply Chain

* Stock move: fixed scheduled outgoing stock move invoicing failing when the linked sale order has no team.

## [8.5.25] (2026-08-13)

### Fixes
#### Base

* Upgrade to AOP 7.4.13
* Partner: fixed Client Situation report balances not displayed when the partner has no assigned user.
* Price list line: fixed the number of decimals not taken into account when creating a price list line.
* Partner: fixed clearing the registration code not clearing SIREN, NIC and tax number, and wrongly showing the invalid registration code label.

#### Account

* Chart of accounts (FR): updated the French general chart of accounts (PCG) to the 2026 version in the l10n referential and demo data.
* Invoice: fixed invoice category not being filled for customer refund invoices.
* Invoice: fixed invoice term remaining amount not updated when reconciling a payment voucher's excess payment move line against another invoice from the move line.
* Invoice term: fixed bank details wrongly required with outgoing Direct debit / IPO / Exchanges payment modes.
* UMR: fixed umrNumber auto-fill generating duplicate values for the same company/partner/date.
* Accounting report: fixed account sort order in custom accounting report detail rows.
* Analytic distribution: fixed a rounding drift where the sum of generated analytic move lines could differ from the source amount.
* Fixed asset: fixed economic and IFRS duration in month set from periodicity type instead of the category duration when generating a fixed asset.
* Payment voucher: fixed the payment wizard showing incorrect due dates and origins on opening, before searching for items to pay, and when loading or resetting selected lines.
* Invoice: fixed a zero-amount supplier invoice (created from mixed stock moves) being blocked at ventilation with a misleading 'already been paid' error.

#### Bank Payment

* Payment session: fixed missing file error issue on bank order confirmation.

#### Budget

* Budget: fixed 'Compute budget distribution' failing with an arithmetic error when the budget key covers an amount that does not divide evenly, and fixed a stray unallocated cent left on the last budget line in that case.

#### Cash Management

* Forecast recap: fixed an issue where an invoice entry reconciled with its payment was still shown as an outstanding payable in the cash flow forecast

#### Contract

* Contract batch: fixed 'Display related contracts' preview not matching the contracts actually processed by the invoicing batch.

#### CRM

* Opportunity: fixed status changes from the list view allowing a missing partner or loss reason.

#### Helpdesk

* Helpdesk: fixed deadline date being cleared when saving a ticket with SLA disabled.

#### Human Resource

* Project: fixed filter on project task of waiting and validated timesheet line dashlets on saved timesheet lines.

#### Production

* Manuf order : fixed no session error when partially completing a manufacturing order with tracking number
* Production: fixed MO and operation staying "In Progress" after a partial finish already covers the planned quantity.
* Production: replaced a NullPointerException with a clear configuration error when computing cycles without a production process line.
* Production: fixed an issue where fully consumed raw materials were omitted from the first manufacturing order closing cost sheet.
* Manuf order: fixed subcontracted manufacturing order production being blocked when the goods receipt lacks a shipment reference/date, by carrying it over automatically from the goods receipt linked to the subcontracting service purchase order.
* Manufacturing order: fixed inconsistent stock move types generated during partial production declarations of a subcontracted manufacturing order, now generating goods receipts for all declarations.
* Production: fixed NPE when adding a consumed product to an operation with no consumed products (per-operation consumption mode).

#### Quality

* Control plan frequency: fixed missing error message when creating a control plan frequency with an already existing name.

#### Sale

* Sale order: fixed global percentage discount computing a wrong discount on the last order line when its quantity is greater than 1.
* Sale order: fixed the version number field being shown on sale orders when the quotation/order split is enabled, since it has no functional purpose there.

#### Stock

* Stock: fixed invoice ventilation being incorrectly blocked after generating a new stock move from a return.
* Stock correction: allowed selecting or creating a tracking number with no prior stock history.

#### Supply Chain

* Stock move: fixed the invoicing status staying at 'Not invoiced' after ventilating a supplier invoice that was manually linked to the stock move without invoice lines generated from it.
* Invoice/Order line: fixed unit price and discounted price columns sharing the same title.
* Supplychain: fixed MRP purchase proposals generating duplicate purchase order lines for the same product instead of consolidating them.


### Developer

#### Helpdesk

TicketServiceImpl constructor changed: AppHelpdeskRepository/AppBaseService params
replaced by AppHelpdeskService.

#### Production

- ProdProcessLineComputationService: modified getNbCycle method signature to throw AxelorException.

#### Quality

Added `ControlPlanFrequencyService.checkUniqueName(ControlPlanFrequency)` method.

## [8.5.24] (2026-07-31)

### Fixes
#### Base

* Partner: fixed registration number cleaning to also strip dots, slashes and hyphens (not just spaces) before validation and SIREN/NIC extraction.
* User: fixed password pattern error message still displayed after a successful random password change.
* Base: fixed Client Situation report showing no sale orders when the partner has no assigned user.

#### Account

* Account: fixed the direction of VAT lines on accounting cutoff moves.
* Invoice: fixed ventilation check on invoice category ignoring displayItemsCategoriesOnPrinting config.
* Accounting batch: fixed the analytic distribution being lost when several move lines are merged into one for the 'Accounting cut-off' batch.
* Invoice: fixed HTML tags in notes causing XML rejection by converting HTML fields to plain text before note creation.
* PaymentReminder: settled invoice terms still printed on the PDF (missing amount_remaining filter)
* Accounting report: fixed wrong values when the acquisition date of fixed asset is equal to the report start date for report type 'Summary of gross values and depreciation'.
* Invoice: fixed the title displayed on the credit notes search popup when merging credit notes.
* Account: fixed missing reported-balance lines for some partners when closing annual accounts with partner allocation enabled.
* MoveLine: fixed VAT system priority to check supplier's VAT on delivery before account's VAT system.
* Account: fixed negative lines not being removed from payment sessions on the first attempt.
* Invoice: fixed temporary files created outside the upload directory when reprinting invoice copies.
* Period: fixed period closure to only process moves from selected journals when closing per journal.
* Invoice: fixed the GED folder keeping the pre-ventilation invoice number after ventilation.

#### Bank Payment

* Bank statement line: fixed BIRT report being empty when bank statement line tables have different physical column orders.

#### Budget

* Global budget: fixed a LazyInitializationException when creating the default budget version.

#### CRM

* CRM: fixed the lead's description not being copied onto the generated opportunity's Customer description field.

#### Human Resource

* Project planning time: fixed unique constraint error when saving multiple planning lines with the same display planned time.
* Partner: fixed default company not being set on the partner created from the employee form.

#### Production

* Product: fixed the access to the parent bill of material from the 'Where-used list' dashlet.
* Production: fixed MRP calculation creating irrelevant manufacturing proposals for unrelated products.
* Sale order line: fixed the domain on production process field to filter by company.
* Production: fixed tracking number continuity during partial production.

#### Sale

* Sale order: fixed manually edited delivery/invoicing address text being overwritten on every save.
* Sale: fixed Cart sale order generation when a trading name is required.

#### Stock

* Stock rules: fixed alert email not sent when recipients are resolved from the user/team templating formula.
* Stock: fixed an issue in tracking number forms.
* Stock: fixed inventory validation failing when tracked and untracked quantities are mixed.
* Stock: fixed untranslated chart status labels caused by corrupted or unnormalized locale values.
* StockMove: reset fullySpreadOverLogisticalFormsFlag when a LogisticalForm is deleted or set back to draft.

#### Supply Chain

* Purchase Order: fixed purchase order amountInvoiced not updated for a credit note generated from a reversion stockMove.
* Supplychain: fixed Cart stock location not defaulted from Partner and cleared when generating the Sale Order.
* Mass stock invoicing: Set fiscal position from partner when invoicing a standalone stock move.
* Purchase order line: fixed line editor being wrongly marked as modified on open when analytic accounts were already set.
* Purchase order: fixed receipt state staying on 'Partially received' when a line's quantity is corrected to 0.
* Sale order: fixed the invoicing state wrongly showing 'Partially invoiced' on a sale order fully reimbursed by a refund invoice generated from a stock move reversion, with no prior sale invoice.
* Purchase order line: fixed the 'Invoiced' flag no longer being set when ventilating a direct invoice, since business-project was removed.
* Sale/Purchase: fixed timetable invoicing status and re-invoicing checks breaking after invoice merging.
* Stock move: fixed incoming partial invoices being marked as fully invoiced after ventilation.
* Invoicing and purchase orders: fixed non-deductible taxes being applied to unrelated deductible tax lines.
* Purchase request: fixed supplier details not populated on generated purchase order.

#### Intervention

* Intervention: fixed tradingNameSet being required on Partner even when the Intervention module is not installed.


### Developer

#### Account

The `InvoiceServiceImpl` constructor now requires a `DMSFileRepository` parameter. Custom
subclasses must inject and forward this dependency.

#### Production

`MrpServiceProductionImpl#createManufOrderMrpLines` gained a new `boolean producedProductInScope`
parameter.

---

Changed SaleOrderLineDomainProductionService.getProdProcessDomain parameters from (saleOrderLine) to (saleOrderLine, saleOrder).

#### Sale

The CartSaleOrderGeneratorServiceImpl and CartSaleOrderGeneratorSupplychainServiceImpl constructors now require an AppBaseService parameter.

#### Stock

```sql
-- Script to update fully_spread_over_logistical_forms_flag field to keep consistent data. Please check data before applying.
UPDATE stock_stock_move sm
SET fully_spread_over_logistical_forms_flag = FALSE
WHERE sm.fully_spread_over_logistical_forms_flag = TRUE
  AND EXISTS (
    SELECT 1 FROM stock_stock_move_line sml
    JOIN sale_sale_order_line sol ON sol.id = sml.sale_order_line
    WHERE sml.stock_move = sm.id AND sol.type_select = 0   -- TYPE_NORMAL
  )
  AND NOT EXISTS (
    SELECT 1 FROM supplychain_packaging_line pl
    JOIN supplychain_packaging pkg ON pkg.id = pl.packaging
    JOIN stock_stock_move_line sml ON sml.id = pl.stock_move_line
    JOIN stock_logistical_form lf ON lf.id = pkg.logistical_form
    WHERE sml.stock_move = sm.id AND lf.status_select = 3
  );
```

#### Supply Chain

Changed the protected method signature
`isStockMoveInvoicingPartiallyActivated(Invoice)` to
`isStockMoveInvoicingPartiallyActivated(StockMove)`.

---

`PurchaseOrderLineTaxComputeService#computeAndAddTaxToList` now requires a
`Map<PurchaseOrderLineTax, Set<PurchaseOrderLine>>` argument containing the purchase order lines
that contributed to each aggregated tax line. Custom callers and implementations must collect
and pass this contribution map.

---

- PurchaseRequestServiceSupplychainImpl: constructor updated with a new `AccountConfigService` parameter.

## [8.5.23] (2026-07-17)

### Fixes
#### Base

* Fiscal position: fixed wrong tax domain on tax equivalence preventing proper reverse charge setup when replacement tax has a different rate than the original tax.
* Product model: fixed wrong tab title 'Product' to display 'Product models' when opening a product model form.
* Data backup: fixed AutoImportModelMap using natural keys that are not guaranteed unique and required causing silent data loss on restore.
* Partner: fixed 'Fill from Sirene API' button triggering name validation before the API fills it.

#### Account

* Accounting batch: fixed the wrong currency amount on the merged move line generated by the 'Accounting cut-off' batch when several move lines are merged into one.
* Invoice: fixed an issue where changing the due date on a draft invoice prevented further editing and left invoice term amounts out of sync with the invoice lines.
* Invoice: fixed a blocking invoice category error when validating with the 'Skip ventilation step' option enabled; the category is now computed automatically before validation.
* Payment session: fixed credit note invoiceTerm staying marked as paid after cancellation.
* Reconcile: fixed wrong remaining amounts on invoice terms and invoices when reconciling multicurrency entries.
* BankDetails: add field InvoiceNoteType.
* Account: fixed fully allocated advance payment with VAT on payment still being proposed on subsequent customer invoices.
* InvoicingPaymentSituation: allowed selecting the same company on several lines as long as one bank details remains available, enforcing uniqueness on the company/bank details couple.

#### Cash Management

* Forecast recap: fixed double counting on partially invoiced orders.

#### Contract

* Contract: fixed invoice origin field always shows version 0 contract ID for versioned contracts.
* Partner: fixed the display of supplier/customer contract panels when partner is not a supplier/customer.

#### CRM

* Lead: fixed company department in generated contact from lead.

#### Human Resource

* EXPENSE: fixed NPE when refreshing an expense after adding an kilometric expense line.

#### Production

* Prod process: fixed filter on stock location of residual product and produced product fields.

#### Stock

* Stock: restore automatic tracking number assignment during Mass Transfer Pick step.
* Stock move: fixed billing address not displayed on delivery BIRT report when address position is set to right.

#### Supply Chain

* Stock move: fixed error when invoicing stock moves for service products without a stock unit.
* Sale/Purchase order: fixed merge quotations action allowing to merge a single quotation.
* Stock move: fixed an error when reverting a merged stock move linked to multiple sale orders.


### Developer

#### Base

`TaxEquivService#getTaxDomain(TaxEquiv, boolean, boolean)` signature changed to `getTaxDomain(TaxEquiv)`.

#### Account

- Added InvoiceTermRecordService as a constructor parameter to InvoiceTermServiceImpl.
- Removed the unused InvoiceTermService constructor parameter from InvoiceTermRecordServiceImpl.
- Added new method boolean checkIfAmountCustomizedInvoiceTerms(List<InvoiceTerm>) to the InvoiceTermService.

---

Invoice form view: added the action-method 'action-invoice-method-compute-invoice-category' into the 'action-invoice-group-before-validate' action-group

---

- Invoice: removed specificNoteOnInvoiceToDisplayPanel and added bank detail note computation in note lists on ventilation.

#### Stock

Added the TrackingNumberService to the MassStockMoveNeedToPickedProductServiceImpl constructor

## [8.5.22] (2026-07-02)

### Fixes
#### Base

* Partner Sirene API: fixed null value in street name computation.
* Data backup: fixed 'Update Import Id' failing for entities with joined table inheritance, and fixed long type fields incorrectly taking the import id value.
* Partner Sirene API: added missing siren api buttons on grid view of customer and supplier.
* Base: fixed address city selection to show only cities matching the entered zip code.
* Barcode: fixed EAN_13 barcode type to accept 13-digit serial numbers.
* Updated xsd schema URL to fix a build issue.
* Product: improved performance when editing a product referenced in a large number of price lists.
* Product category: fixed drag and drop in tree view.
* Discount: fixed discount amount not being emptied after changing discount type select
* added missing french translation for 'Template Rules' and 'Routings'.
* Update studio dependency to 3.5.9
* Unit conversion: display a clear error message when the formula evaluation fails.
* Base: fixed duplicate default address on partner after merge.

#### Account

* Reconciliation: fixed NPE when unlettering an advance payment move with tax payment move lines having no reconcile.
* Invoice line: fixed duplicate product, filter on supplier and type fields briefly shown on new line popup.
* Account: fixed ArithmeticException when saving a tax line with rate exceeding 2 decimal digits.
* Invoice: fixed invalid PDF signature on printed invoice; single copy is served unchanged and multiple copies are re-signed after merging.
* Move line/Move line query/Reconciliation: display an error message when a selected moveLine belongs to an invoice with a pending payment.
* Invoice: fixed ventilation failing with tax amounts not equal when several invoice lines share the same product account with analytic distribution template.
* Invoice: fixed regenerated invoice PDF copies being returned without the certificate signature.
* Invoice: removed 'Updated copy' option from the Reports print wizard for supplier invoices and supplier credit notes.
* Move line: fixed lettering without partner ignoring payment difference threshold, causing always-partial reconciliation.
* Invoice: pre-fill the default account and taxes on invoice lines without a product using the partner's accounting situation.
* Account: fixed reverse-charge VAT lines missing on auto counterpart when supplier has a default expense account.
* Invoice term : fixed readonly condition of due date in form view opening from menu.
* Payment Voucher: display proper error message when cheque deposit journal is not configured.
* Move line: fixed the display of the company currency in grid views and form.
* Move: fixed financial discount miscalculated on manual journal entries with reverse-charge (intra-EU / import) VAT.
* Invoice: fixed cannot set back to draft a canceled invoice due to required condition.
* Account: fixed Mass Entry validation failing when move lines have different partners.
* Accounting batch: fixed the date of analytic distribution lines on generated moves to use the move accounting date instead of the origin date for the 'Accounting cut-off' batch.
* Invoice: fixed anomaly traceback not saved when mass ventilation fails.
* Invoice: fixed internal server error when recording a payment on a foreign currency invoice where the company-currency micro-residual converts to zero in the invoice currency.

#### Bank Payment

* Bank payment: fixed CFONB120 multi-period import rejected on non-chronological period order.

#### Contract

* Contract: fixed 'Initial price per year' and 'Yearly price revalued' showing 0.00 in contract line grid on draft amendments.
* Contract: fixed fiscal position not being set on generated invoice.
* Contract: fixed close button appears after a termination that failed due to the notice period.

#### CRM

* Event: fixed opportunity, event lead and partner linked via relatedToSelect not displayed on event-grid.

#### Human Resource

* Expense: fixed ventilation failing when the VAT system could not be resolved from the partner accounting situation.

#### Production

* Production: fixed stock reservation not requested when planning a Manufacturing Order with 'Auto request qty for manuf orders' enabled.
* Production: fixed sub manufacturing orders being created with zero or negative quantity when sub-component stock covers the requirement.
* Sale order: fixed the error on confirmation when both customerStockMoveGenerationAuto and autoPlanManufOrderFromSO are activated.
* Manuf order: fixed duplicate in and out stock moves while planning manuf orders from diff tabs.

#### Sale

* Sale order: fixed global discount changes not being applied to the order lines, so the per-line discounts (and the discounts carried to the invoice) are now recomputed when the global discount type or amount changes.
* Sale order: on the editable sale order line grid, the discount type and discount amount fields are now correctly set as read-only according to the global discount management.
* Sale order: fixed subtotal cost price that could not be modified.
* Sale order: fixed add line from configurator button not available on confirmed sale order being edited.
* Sale order: made the per-line discount fields read-only in the editable grid when a global discount is set on the order, consistently with the form view.
* Sale dashboard: fixed inconsistencies between charts due to incorrect date bounds, missing company filter, and non-YTD comparison in turnover charts.

#### Stock

* Product: fixed stock indicators to show variants stocks for product model.
* Mass stock move: fixed an error occurring when using 'Pick all' or 'The rest'.
* Tracking number: fixed error when creating new tracking number from menu.
* Stock rules: fixed wrong refill type filter when product by companies feature is enabled.

#### Supply Chain

* Sale order: fixed deletion of a sale order line failing when a canceled stock move line still referenced it.
* Sale: fixed mass invoicing to process only selected customer deliveries.
* Stock: fixed logistical form dashlet on customer deliveries incorrectly showing all existing logistical forms instead of only those linked to the stock move, and added automatic logistical form creation on outgoing stock move save.
* Stock move: fixed logistical form not cleared when duplicating a stock move.
* Purchase: fixed mass invoicing to process only selected delivery receipts.
* MRP: fixed issue with deleted record reappearing in draft status after refresh.
* Purchase order: fixed invoice generation allowed on a totally invoiced purchase order.
* Supplychain: fixed MRP Family not grouping purchase proposals when demands fall exactly on the day window limit.
* Purchase: fixed invoice qty set to 0 when regenerating after cancellation.
* MRP: fixed duplicate sales forecast lines in MRP result.


### Developer

#### Account

- MoveLineConsolidateService: modified findConsolidateMoveLine method signature, changed first parameter from Map<List<Object>, MoveLine> map to Map<List<Object>, List<MoveLine>> map.

---

Added `AccountingSituationService` and `FiscalPositionAccountService` as constructor parameters to `InvoiceLineGenerator`.
Added `AccountingSituationService` and `FiscalPositionAccountService` as constructor parameters to `InvoiceLineServiceImpl` and its subclasses.

#### Production

- SaleOrderLineMOGenerationSingleLineService: `generateManufOrders()` signature updated — added `BigDecimal grossQtyRequested` parameter.
- SaleOrderLineMOGenerationService: `generateManufOrders()` signature updated — added `BigDecimal grossQtyRequested` parameter.
- ProductionOrderSaleOrderMOGenerationService: `generateManufOrders()` signature updated — added `BigDecimal grossQtyRequested` parameter.

#### Sale

-- Script
ALTER TABLE sale_sale_order_line
  ADD COLUMN IF NOT EXISTS manual_sub_total_cost_price numeric(20, 3),
  ADD COLUMN IF NOT EXISTS is_sub_total_cost_price_manually_edited boolean;

#### Supply Chain

The `onDelete` actions `action-mrp-validate-delete-mrp-reset` and
`action-mrp-validate-delete-multi-mrp-reset` have been removed from the MRP form and
grid views. The `MrpManagementRepository.remove()` override that was incorrectly
resetting and saving the record instead of deleting it has been replaced with a correct
implementation that deletes associated `MrpLine` records before removing the MRP itself.

```sql
DELETE FROM meta_action WHERE name = 'action-mrp-validate-delete-mrp-reset';
DELETE FROM meta_action WHERE name = 'action-mrp-validate-delete-multi-mrp-reset';
```

## [8.5.21] (2026-06-18)

### Fixes
#### Base

* Upgrade AOP version to 7.4.12
* Birt report: fixed file not found error and concurrent generation conflicts when printing birt reports.
* Expense: fixed electronic signature failure when the uploaded file has a short filename.

#### Bank Payment

* Bank reconciliation: fixed wrong translation of warning message when selecting lines.
* Bank order: included the invoice's printedPDF file in the 'Display invoice' document list.

#### Quality

* Quality: moved the control plan line 'Type of control device' field from a production view extension into the quality views, conditioned on the production app.

#### Stock

* Stock location: fixed poor performance of stock location value's formula.
* Stock move: fixed logistical forms dashlet showing all logistical forms instead of only those linked to the current stock move.


### Developer

#### Bank Payment

Added MetaFiles as parameter in BankOrderLineOriginServiceImpl constructor
Added MetaFiles as parameter in BankOrderLineOriginServiceHRImpl constructor

## [8.5.20] (2026-06-11)

### Fixes
#### Base

* Partner: preserve isProspect, isCustomer and isSupplier flags when filling from Sirene API.
* Invoice: fixed concurrent BIRT PDF generation causing file error when multiple users ventilate invoices simultaneously.
* Product: fixed packaging products not appearing in purchase order line product selection due to missing expense value.
* Sequence: fixed sequence number generation failing in multi-tenant environments.
* Tax: fixed archived taxes still appearing in the tax selection on invoice lines and move lines.
* Partner: fixed partner sequence being auto-generated during import even when generate sequence option is disabled.

#### Account

* Payment session: fixed bank order generation losing invoice terms when the session exceeds one batch of 10 terms.
* Invoice: fixed has pending payments boolean stays true on fully paid invoices.
* Invoice: invoice email template now renders the invoice number correctly.
* AccountChart: removed stale finDiscount account columns from l10n FRA/GBR account management CSV that reference fields no longer on AccountManagement entity.
* Analytic move line query: fixed analytic account value not displayed in reverse query parameter list in readonly mode.
* Payment session: fixed unselected invoice terms not fully released.
* AccountChart: fixed l10n FRA/GBR account management CSV to use saleTaxSet and purchaseTaxSet instead of removed saleTax/purchaseTax fields.
* Invoice payment: fixed financial discount duplicated on invoice with fiscal position with reverse charge tax resulting in unbalanced payment move.
* Payment Session: fixed validation failing with RECONCILE_4 error when session contains an invoice and a refund on the same partner in a foreign currency.
* Account management: removed obsolete financialDiscountAccount column from CSV import files.

#### Bank Payment

* Bank statement: fixed printing of bank statement by restoring compatible BIRT report format version.

#### Budget

* Budget: fixed committed amount not updated if a budget distribution line is deleted.
* Budget: fixed draft orders being included in the committed amount.

#### Contract

* Contract: fixed validation to prevent setting a first period end date earlier than today when no supposed activation date is defined.

#### Helpdesk

* Client portal / Ticket: fixed company tickets ('Assign to supplier') filter.

#### Human Resource

* HR config: fixed wrong expense notification templates and removed duplicated entries in HR configuration demo data.

#### Production

* Sale order line: fixed the domain on bill of material field.
* Unit cost calculation: fixed calculation process that ignored products with default BOM set at ProductCompany level.
* Bill of material: fixed error while customizing bills of material directly from sales order lines.

#### Purchase

* Purchase order: fixed the order of purchase order lines during duplication.

#### Sale

* Sale order: fixed duplicate reference label warning badge shown by default on new sale order form (inverted condition).
* Sale order: fixed total cost price is not updated when modifying sale order line list qty.

#### Stock

* Stock move: fixed the missing form view and grid view for all fields in the links panel.
* Stock report: fix future quantity chart to include overdue movements at D+1.
* Stock location: fixed stock location value always displaying 0 in form view.
* Stock move: fix lazy initialization exception when sending automatic email on realization.
* Stock: preserved ProductCompany avg/cost price on zero-stock normal depletion.
* Stock correction: fixed error when validating a stock correction for non stock managed product.
* Stock: fixed false conformity errors during stock move realization caused by lazy or detached stock move data.

#### Supply Chain

* Sale order: removed duplicated AppBaseService parameter in SaleOrderOnChangeSupplychainServiceImpl constructor.
* Supplychain batch: fixed NPE when no period is set in 'Update stock history' batch.
* Invoice: fixed the global discount on invoices generated from the stock move.
* Stock move invoicing: fixed NPE and unit conversion error on title lines when computing non-canceled invoice quantity.
* MRP: fixed error when running calculation with sub-categories taken into account.
* Invoice: fixed NPE in getQtyToInvoice when invoice line has no unit.
* Invoice: fixed the global discount on invoices generated from the sale order.
* Sale order: fixed the error when invoicing a sale order line with a discount and unit prices set to more than 2 decimal places.

#### Intervention

* Intervention type: fixed error when selecting a range in the range lists.


### Developer

#### Production

Changed SaleOrderLineDomainProductionService.getBomDomain parameters from (saleOrderLine) to (saleOrderLine, saleOrder).

#### Sale

The action-attrs `action-sale-sale-order-attrs-external-reference` and the dummy
field `$duplicateExternalReference` (along with its viewer badge) have been removed
from the SaleOrder form view. The duplicate external reference warning is now handled
through the `duplicateReferenceLabel` field, set by
`SaleOrderViewServiceImpl.hideDuplicateReferenceLabel`.

The `externalReference` field `onChange` now points to the existing
`action-sale-order-attrs-external-reference` action.

```sql
DELETE FROM meta_action WHERE name = 'action-sale-sale-order-attrs-external-reference';
```

---

`SaleOrderLineDetailsPriceService.computeSubTotalCostPrice` is now public instead of protected.

#### Stock

-- Script
DELETE FROM meta_action WHERE name = 'action-stock-location-record-set-stock-location-value-btn';

---

WeightedAveragePriceService: added resetAvgPriceForProducts(Set<Long> productIds).
Constructors of StockMoveServiceImpl, StockMoveServiceSupplychainImpl, and StockMoveServiceProductionImpl now require WeightedAveragePriceService.

---

`StockMoveRepository` has been added as a constructor-injected variable in `StockMoveLineServiceImpl`.
`StockMoveLineService#checkConformitySelection(StockMoveLine, StockMove)` now returns whether conformity is missing instead of throwing the conformity functional error directly.

#### Supply Chain

Added `InvoiceGlobalDiscountService` as parameter in `StockMoveInvoiceServiceImpl` constructor.
Added `computePriceBeforeGlobalDiscount(GlobalDiscounter)` method to `InvoiceGlobalDiscountService` interface.

---

Added `InvoiceGlobalDiscountService` as parameter in `SaleOrderInvoiceServiceImpl` constructor.
Added `computePriceBeforeGlobalDiscount(GlobalDiscounter)` method to `InvoiceGlobalDiscountService` interface.

---

Removed duplicated AppBaseService parameter in `SaleOrderOnChangeSupplychainServiceImpl̀` constructor.

## [8.5.19] (2026-05-28)

### Fixes
#### Base

* Update Axelor Open Platform to 7.4.11
* Unit conversion: fixed an error that could occur during processes involving unit conversions.
* Partner: fixed missing name of panel-dashlets.
* Mailing list message: fixed 'My Mailing lists' visibility to limit users from viewing non-shared mailing lists.

#### Account

* Invoice: restored automatic generation of invoice notes on ventilation.
* Accounting report: fixed wrong French translation for DAS2 contact partner phone missing message.
* Accounting report: fixed French translation for missing account reporting sequence error message.
* Invoice: fixed cannot cancel an advance invoice which is not paid yet.
* Move: fixed wrong French translation for move deletion error message.
* Accounting report: fixed aged balance query to include credit move lines and preserve selected report type when applying model.
* Invoice: fixed NPE when selecting the origin date before the partner on a supplier invoice.
* Account: fixed invoice PFP status update after term validation from move line view.
* Closure assistant: fixed grid view fields to display fiscal year and company correctly.
* Invoice: fixed 'Authorize auto reconcile on invoice' fails to impute existing credit notes due to unexpected Compensation check.
* Invoice: fixed ventilation failure when a deductible tax line is shared by invoice lines with and without a co-applied non-deductible tax.
* ACCOUNTING: added 'Payment' application type to cancel reason and dedicated menu.
* FEC Import: fixed reconcile group imported when validation is not activated or anomaly encountered, and orphaned reconcile groups are now deleted.

#### Helpdesk

* Client portal / Ticket: fixed resolved tickets filter which uses invalid statusSelect field in client portal dashboard.
* Ticket: fixed end date is not being set when resolving the ticket.

#### Human Resource

* Expense: fixed an error where ventilating an expense with multiple expense lines on different dates with taxes caused a 'duplicate tax movelines' error.

#### Marketing

* Campaign: fixed emailing report panel always visible regardless of emailing boolean.

#### Production

* Manuf order: fixed an issue where the stock move generated for scrapped products on a manufacturing order was empty.
* Production: fixed internal server error on manufacturing dashboard.
* Sale order: fixed the sale order line price when BOM is exploded into details.

#### Purchase

* Purchase order: fixed stock moves fragmented when line stock location is empty.
* Purchase request: fixed missing translation on generated purchase orders tab title.

#### Sale

* Sale order pricing: pricing scale values are no longer overwritten by the standard line recomputation on change or save.
* Sale order: fixed end of pack line is not inherited on the sale order when 'Split quotations and orders' is activated.

#### Stock

* Stock move: fixed an error occurring when using 'Pick all' on a mass stock move.
* Stock: fixed inventory validation not updating the last inventory date and quantity on sub-location stock lines.
* Stock: fixed Stock financial data report history lookup causing severe slowdown and incorrect zero-quantity valuation snapshots.

#### Supply Chain

* Supplychain: fixed sale order confirm with automatic stock move generation.
* Sale order: fixed bad injection of InvoiceServiceSupplychainImpl instead of interface in SaleOrderInvoiceServiceImpl.


### Developer

#### Base

`UnitConversionServiceImpl.unitConversionCache` is now `static` and shared across all instances instead of being allocated per instance.

#### Account

Added InvoiceNoteService as parameter in InvoiceServiceImpl constructor
Added InvoiceNoteService as parameter in InvoiceServiceSupplychainImpl constructor

---

Added MoveLineRepository and ReconcileGroupRepository to FECImporter constructor.

#### Helpdesk

Added TicketStatusService as parameter in ClientViewServiceImpl constructor

#### Human Resource

The method `computeExpenseLinesTotalTax` in `ExpenseVentilateServiceImpl` was refactored to group
tax amounts by `(TaxLine, vatSystem)` instead of by date. Tax move lines now have `taxLineSet`,
`taxRate`, `taxCode`, and `vatSystemSelect` properly set to avoid duplicate detection.

New class `ExpenseTaxConfiguration` was added to handle tax grouping.

Modified files:
- `ExpenseVentilateServiceImpl.java`
- `ExpenseTaxConfiguration.java` (new)

#### Sale

- Changed return type of `SaleOrderLinePricingService.computePricingScale` from `void` to `Map<String, Object>`.
- Added `AppBaseService appBaseService` and `SaleOrderLinePricingService saleOrderLinePricingService` in `SaleOrderLineComputeServiceImpl` and `SaleOrderLineComputeSupplychainServiceImpl`.

#### Supply Chain

The constructor of `SaleOrderInvoiceServiceImpl` (and its subclasses `SaleOrderInvoiceContractServiceImpl`, `SaleOrderBudgetServiceImpl`) has changed.
`InvoiceServiceSupplychainImpl invoiceService` has been replaced by two interface-typed parameters:
- `InvoiceService invoiceService`
- `InvoiceServiceSupplychain invoiceServiceSupplychain`

## [8.5.18] (2026-05-13)

### Fixes
#### Base

* Product: fixed code of packaging product demo data.
* Price list: fixed partner price list panel title not reflecting the price list type.

#### Account

* Move: fixed functional origin badge not displayed in form view.
* Closure assistant: fixed error on required fields when creating a new annual closure.
* Payment session: fixed unbalanced accounting move when re-validating a session containing a refund after cancelling a bank order.
* Analytic review: fix detached entity error when reversing many analytic move lines.

#### Contract

* Contract: prevent enabling grouped invoicing without automatic invoicing.

#### Human Resource

* Message template: fixed demo data import overriding 'Changed password' message template due to importId conflicts in expense templates.

#### Production

* Manuf order: fixed an issue where subcontracting cost was halved on intermediate cost sheets, and removed the restriction blocking partial real quantity changes on outsourcing service stock move lines.
* Production: machine operating duration is now correctly updated when finishing an operation order.

#### Project

* Project task: changed highlight of column to row in grid view.

#### Quality

* Control entry: unified the java process used by all add control entry buttons.
* Quality: fixed init data for control type name and translated control entry plan line fields.
* Quality: fixed view layout for control entry, control plan, and stock move line.

#### Sale

* Sale order: fixed error when adding a title line in sale order line details list.

#### Stock

* Stock move: fixed availability status computed on expected quantity instead of real quantity.
* Stock move: fixed the display of lines with 0 quantity in Picking order BIRT report.
* Stock API: fixed required fields check on realization of supplier stock move when 'Require to fill the shipment information' is enabled.
* Stock move: fixed error on product removal on planned supplier arrival.
* Stock move: removed the quality control entry panel from the stock move form.

#### Supply Chain

* Stock reservation: fixed an issue where the requested reserved quantity was capped on the planned quantity instead of the real quantity when the auto-fill delivery real quantity configuration was enabled.


### Developer

#### Quality

ControlEntryService: added addControlEntry(Context) and onControlPlanChange(ControlEntry) methods.
ControlEntryServiceImpl: constructor now requires ControlPlanRepository and ControlEntryRepository.
ControlEntryProductionServiceImpl: new class in axelor-production extending ControlEntryServiceImpl.

-- Script
DELETE FROM meta_action WHERE name IN (
  'action-product-view-add-control-entry',
  'action-manuf-order-view-add-control-entry',
  'action-operation-order-view-add-control-entry',
  'action-stock-move-line-view-add-control-entry',
  'action-tracking-number-view-add-control-entry',
  'action-control-plan-attrs-control-plan-on-change'
);

#### Stock

-- Script
DELETE FROM meta_action WHERE name IN ('action-stock-move-view-control-entry', 'action-stock-move-view-add-control-entry');

## [8.5.17] (2026-04-30)

### Fixes
#### Base

* Company: new legal information fields
* Update studio dependency to 3.5.8.
* Advanced export: fixed duplicated rows when a selection field is overridden.
* File source connector: fixed SFTP private key path not resolved error.
* Base: fixed batch history panel refresh after first save on a new record.
* ProjectPlanningTime: fixed projectPlanningTime's endDateTime computation issue
* Company: replaced the display of workshopList with a panel dashlet.
* Base: fixed intermittent 'file could not be generated' error during sale order finalization by closing the FileInputStream after attach.
* Base: fixed per-company configuration grids rendering empty when multi-company mode is disabled.
* Partner: fixed missing automatic completion of type, company and currency when creating a third party using Sirene API.
* PriceList: fix typeSelect field not editable when creating from Referential
* AppService: add cacheable() on getApp queries to reduce DB load for app configuration lookups.

#### Account

* Accounting reports: fixed empty custom report generated on a newly created company.
* Invoice line: new field eco-tax amount and mention, with default defined on product.
* Invoice: fixed 'Suppl. Invoices to pay' to include validated advance payment invoices too.
* Invoice: add vatSystemSelect field
* InvoiceNote: updated modelisation to extract invoice type in a new separate object.
* Invoice: fixed BIRT report failing with 'column does not exist' and duplicate column metadata after the vatLiabilitySelect/vatSystemSelect rename.
* Accounting batch: fixed opening-only close/open accounts batch failing when generate result move is enabled.
* Move: fixed MappingException when changing payment condition on an unsaved duplicated move.
* BankDetails: add field InvoiceNoteType.
* Account: add dedicated merge action for customer and supplier credit notes.
* AccountConfig: New field penaltyRateNote to separate penalty rate note from legal note
* Vat exemption reason: added VAT exemption reason in VAT summary table in invoice and sale order reports.
* Accounting report: fixed 'DADS report declaration preparatory process' report to work when company's customer account is not configured.
* Vat exemption reason: added VAT exemption reason management on invoices, sale orders, and purchase orders.
* Payment Session: fixed pagination skipping invoice terms beyond the first page during session validation.
* Account: hide print button in mass entry grid and form views.
* InvoiceNote: updated management of invoice category.

#### Bank Payment

* Bank reconciliation: fix isPosted flag and ending balance calculation
* Bank statement: fix column width and font in Birt reports.
* Move: fixed HibernateException on onLoad after generating counterpart when invoice terms are created.

#### Budget

* Sale order: fixed same name panel in sale order form.

#### Cash Management

* Opportunity : fixed company bank details not auto-filled on opportunity and not carried over to sale order.
* Forecast: exclude archived reports and summaries from dashboard.

#### Contract

* Contract: filled ref/refId on traceback so the failing contract is identified when a batch raises an error.

#### Human Resource

* HR: added button to display accounting moves linked to an expense.
* Timesheet: fixed timesheet line unit display
* HR batch: fixed french translation for leave reasons field in leave management batch.

#### Production

* Manufacturing order: fixed double WAP computation and duplicate stock location line history entry when finishing a manufacturing order.
* Production: fixed NPE and incorrect form displayed when clicking a component node in the BOM tree view.
* Sale order: use AppSaleService to fetch AppSale configuration.
* MRP: included manufacturing orders consuming a product when MRP is filtered on raw materials, so projected stock reflects expected consumption.

#### Purchase

* Call tender: fixed the currency error when generating a purchase order due to a contact being selected as supplier partner.
* Purchaser order: fixed migration script which is incorrectly setting amount invoiced to 0 on all purchase orders.
* Purchase: allow editing trading name on draft purchase orders.
* Call tender: fixed error when generating purchase order without a company.

#### Quality

* Company: fixed french translation of Quality config button.

#### Sale

* Sale order: fixed multiple quantities check skipped on a new sale order line.
* Sale: fixed performance issue in sale order line loading caused by repeated DI resolution.
* Sale order line: fixed type selection in sale order line when pack management is disabled.
* Sale order line: fixed delivery state hilite regardless of sale order status.
* Sale order : fixed error when adding a pack without any products while editable tree view is activated.

#### Stock

* Inventory: fixed duplicate inventory lines for tracked products when filling lines.
* Stock location: fixed drag and drop in tree view.
* Stock location: fixed an error when saving a valued stock location.
* Stock location: fixed value indicator not displayed in edit mode.
* StockMove: fixed NPE when we mass invoice and the stock move has an address null.
* Stock: fixed stock location form marked dirty when opened.
* Stock: fixed demo data import failure caused by a missing carrier partner reference in stock_logisticalForm.

#### Supply Chain

* Sale order: fixed customer credit overrun not being detected at quotation finalization when the current quotation pushes the total above the accepted credit.
* Supplychain: fixed performance issue in sale order to stock move generation for orders with many lines.
* MRP: fixed NullPointerException in MRP processing when a product had a null productTypeSelect or excludeFromMrp.
* Sale Order: fixed LazyInitializationException when generating stock moves for lines with different estimated shipping dates.


### Developer

#### Base

- Company: New fields legalInformation and legalFormAndCapital.

Script to run : 
ALTER TABLE base_company                                                                                                                                    
    ADD COLUMN IF NOT EXISTS legal_information VARCHAR(255),                                                                                                
    ADD COLUMN IF NOT EXISTS legal_form_and_capital VARCHAR(255);

---

- PartnerGenerateService: modified configurePartner method signature to include a new parameter Map<String, Boolean> partnerTypeData.

#### Account

- Product: New fields defaultEcoTaxAmount and defaultEcoTaxMention.
- InvoiceLine: New fields ecoTaxAmount and ecoTaxMention.

Script to run : 
ALTER TABLE base_product
  ADD COLUMN IF NOT EXISTS default_eco_tax_amount DECIMAL(20,10),
  ADD COLUMN IF NOT EXISTS default_eco_tax_mention VARCHAR(255);

ALTER TABLE account_invoice_line
  ADD COLUMN IF NOT EXISTS eco_tax_amount DECIMAL(20,10),
  ADD COLUMN IF NOT EXISTS eco_tax_mention VARCHAR(255);

---

add vatSystemSelect field on invoices and simplified computation process using previous partner.accountingSituation.vatSystemSelect

- Invoice: New field vatSystemSelect.

Script to run: 
-- 1. Add vat_system_select column on account_invoice
ALTER TABLE account_invoice
    ADD COLUMN IF NOT EXISTS vat_system_select INTEGER;

-- 2. Backfill supplier invoices (operation_type_select IN (1, 2))
-- from AccountingSituation of the invoice's partner
UPDATE account_invoice inv
SET vat_system_select = sit.vat_system_select
FROM account_accounting_situation sit
WHERE sit.partner = inv.partner
  AND sit.company = inv.company
  AND sit.vat_system_select IN (1, 2)
  AND inv.operation_type_select IN (1, 2)
  AND inv.status_select IN (1, 2, 3)
  AND inv.vat_system_select IS NULL;

-- 3. Backfill customer invoices (operation_type_select IN (3, 4))
-- from AccountingSituation of the company's partner
UPDATE account_invoice inv
SET vat_system_select = sit.vat_system_select
FROM account_accounting_situation sit, base_company c
WHERE c.id = inv.company
  AND sit.partner = c.partner
  AND sit.company = inv.company
  AND sit.vat_system_select IN (1, 2)
  AND inv.operation_type_select IN (3, 4)
  AND inv.status_select IN (1, 2, 3)
  AND inv.vat_system_select IS NULL;

-- 4. Fallback: default to 1 (Standard regime) for unresolvable invoices
UPDATE account_invoice
SET vat_system_select = 1
WHERE vat_system_select IS NULL OR vat_system_select = 0;

---

Replace free-text name/type fields on InvoiceNote with a M2O reference
to a new InvoiceNoteType entity (code + name).
This standardizes note classification using UNTDID 4451 codes
(AAB, AAI, ABL, ACC, ADN, BAR, BAQ, BLU, PMT, PMD, REG, SUR)
for electronic invoicing compliance.

Steps:
1. Create account_invoice_note_type table with standard reference data
2. Add invoice_note_type FK column on account_invoice_note
3. Migrate existing records: match type → code, create new types for unmatched
4. Add invoice_note_type FK column on base_bank_details (#110332)
5. Drop old columns (name, type) from account_invoice_note

Script to run : 
-- 1. Create InvoiceNoteType table
CREATE TABLE IF NOT EXISTS account_invoice_note_type (
  id BIGINT NOT NULL,
  version INTEGER DEFAULT 0,
  archived BOOLEAN,
  created_on TIMESTAMP,
  updated_on TIMESTAMP,
  created_by BIGINT,
  updated_by BIGINT,
  import_id VARCHAR(255),
  import_origin VARCHAR(255),
  attrs JSONB,
  code VARCHAR(255) NOT NULL,
  name VARCHAR(255) NOT NULL,
  CONSTRAINT account_invoice_note_type_pkey PRIMARY KEY (id)
);

CREATE SEQUENCE IF NOT EXISTS account_invoice_note_type_seq START WITH 1 INCREMENT BY 1;

-- Reset sequence to max existing id if table already has data
SELECT setval('account_invoice_note_type_seq',
  GREATEST((SELECT COALESCE(MAX(id), 0) FROM account_invoice_note_type) + 1, 1), false);

-- 2. Insert standard UNTDID 4451 reference data
INSERT INTO account_invoice_note_type (id, version, code, name, created_on)
SELECT nextval('account_invoice_note_type_seq'), 0, v.code, v.name, NOW()
FROM (VALUES
  ('AAB', 'Payment term'),
  ('AAI', 'General information'),
  ('ABL', 'Government information'),
  ('ACC', 'Factor assignment clause'),
  ('ADN', 'Type of transaction reason'),
  ('BAR', 'Processing Instructions'),
  ('BAQ', 'VAT exemption reason'),
  ('BLU', 'Waste information'),
  ('PMT', 'Payment information'),
  ('PMD', 'Payment detail/remittance information'),
  ('REG', 'Regulatory information'),
  ('SUR', 'Supplier remarks')
) AS v(code, name)
WHERE NOT EXISTS (
  SELECT 1 FROM account_invoice_note_type t WHERE t.code = v.code
);

SELECT setval('account_invoice_note_type_seq',
  GREATEST((SELECT COALESCE(MAX(id), 0) FROM account_invoice_note_type) + 1, 1), false);

-- 3. Add invoice_note_type FK column on account_invoice_note
ALTER TABLE account_invoice_note
  ADD COLUMN IF NOT EXISTS invoice_note_type BIGINT;

-- 4. Migrate existing InvoiceNote records

-- 4a. Create InvoiceNoteType for unmatched non-null types
INSERT INTO account_invoice_note_type (id, version, code, name, created_on)
SELECT
  nextval('account_invoice_note_type_seq'),
  0,
  sub.type,
  COALESCE(sub.first_name, sub.type),
  NOW()
FROM (
  SELECT
      n.type,
      (SELECT n2.name
       FROM account_invoice_note n2
       WHERE n2.type = n.type
         AND n2.name IS NOT NULL
         AND n2.name <> ''
       LIMIT 1) AS first_name
  FROM account_invoice_note n
  WHERE n.type IS NOT NULL
    AND n.type <> ''
    AND n.type NOT IN (SELECT code FROM account_invoice_note_type)
  GROUP BY n.type
) sub;

-- 4b. Link InvoiceNote records to their InvoiceNoteType
UPDATE account_invoice_note n
SET invoice_note_type = t.id
FROM account_invoice_note_type t
WHERE n.type IS NOT NULL
AND n.type != ''
AND n.type = t.code;

-- 4c. Log count of notes left with NULL invoice_note_type
-- (notes whose original `type` was NULL or empty).
DO $$
DECLARE
  null_count BIGINT;
BEGIN
  SELECT COUNT(*) INTO null_count
  FROM account_invoice_note
  WHERE invoice_note_type IS NULL;
  IF null_count > 0 THEN
      RAISE NOTICE
          '[#109676] % InvoiceNote rows left without invoice_note_type (original type was NULL or empty)',
          null_count;
  END IF;
END $$;

-- 5. Add FK constraint
ALTER TABLE account_invoice_note
  DROP CONSTRAINT IF EXISTS fk_account_invoice_note_invoice_note_type;

ALTER TABLE account_invoice_note
  ADD CONSTRAINT fk_account_invoice_note_invoice_note_type
  FOREIGN KEY (invoice_note_type)
  REFERENCES account_invoice_note_type(id);

-- 6. Add invoice_note_type FK column on base_bank_details (#110332)
ALTER TABLE base_bank_details
  ADD COLUMN IF NOT EXISTS invoice_note_type BIGINT;

ALTER TABLE base_bank_details
  DROP CONSTRAINT IF EXISTS fk_base_bank_details_invoice_note_type;

ALTER TABLE base_bank_details
  ADD CONSTRAINT fk_base_bank_details_invoice_note_type
  FOREIGN KEY (invoice_note_type)
  REFERENCES account_invoice_note_type(id);

-- 7. Drop old columns
ALTER TABLE account_invoice_note
  DROP COLUMN IF EXISTS name,
  DROP COLUMN IF EXISTS type;

---

- Invoice: removed specificNoteOnInvoiceToDisplayPanel and added bank detail note computation in note lists on ventilation.

Script to run: 
ALTER TABLE base_bank_details
  ADD COLUMN IF NOT EXISTS invoice_note_type BIGINT;

ALTER TABLE base_bank_details
  DROP CONSTRAINT IF EXISTS fk_base_bank_details_invoice_note_type;

ALTER TABLE base_bank_details
  ADD CONSTRAINT fk_base_bank_details_invoice_note_type
  FOREIGN KEY (invoice_note_type)
  REFERENCES account_invoice_note_type(id);

---

- AccountConfig: New field penaltyRateNote.

Script to run : 
ALTER TABLE account_account_config
  ADD COLUMN IF NOT EXISTS penalty_rate_note TEXT;

---

A new entity `VatExemptionReason` (table `account_vat_exemption_reason`) has been introduced in
axelor-base to store standard EU/FR VAT exemption codes (e.g. VATEX-EU-AE, VATEX-EU-IC, VATEX-EU-G).

The `vatExemptionReason` field (many-to-one to `VatExemptionReason`) has been added to the following entities:
- `TaxEquiv` (axelor-base) — statically assigned per tax equivalence rule
- `FiscalPosition` (axelor-base) — fallback reason when customerSpecificNote is true
- `Partner` (axelor-base) — partner-level override when customerSpecificNote is true
- `InvoiceLine` (axelor-account)
- `InvoiceLineTax` (axelor-account)
- `SaleOrderLine` (axelor-sale)
- `SaleOrderLineTax` (axelor-sale)
- `PurchaseOrderLine` (axelor-purchase)
- `PurchaseOrderLineTax` (axelor-purchase)

Resolution logic (implemented in `OrderLineTaxService.resolveVatExemptionReason`):
- If `fiscalPosition.customerSpecificNote` is true: use `partner.vatExemptionReason`, falling back to `fiscalPosition.vatExemptionReason` if the partner reason is null.
- Otherwise: use `taxEquiv.vatExemptionReason`.

The specific note displayed on the document is now sourced from `vatExemptionReason.note` when present,
falling back to `taxEquiv.specificNote`.

--- Constructor changes ---

`InvoiceLineServiceImpl` — new parameter `OrderLineTaxService orderLineTaxService` added at the end.

`InvoiceLineSupplychainService` (axelor-supplychain) — new parameter `OrderLineTaxService orderLineTaxService` added.

`SaleOrderLineTaxServiceImpl` — new parameter `OrderLineTaxService orderLineTaxService` added at the end.

`SaleOrderLineFiscalPositionServiceImpl` — new parameter `OrderLineTaxService orderLineTaxService` added at the end.

`SaleOrderLineProductServiceImpl` — new parameter `OrderLineTaxService orderLineTaxService` added at the end.

`SaleOrderLineProductSupplychainServiceImpl` (axelor-supplychain) — new parameter `OrderLineTaxService orderLineTaxService` added; forwarded to super().


--- New API ---

`OrderLineTaxService` (axelor-base):
  VatExemptionReason resolveVatExemptionReason(FiscalPosition fiscalPosition, TaxEquiv taxEquiv, Partner partner);

--- Demo data ---

New file `account_taxExemptionReason.csv` (EN and FR) providing 11 standard EU/FR exemption reason records.
Existing file `account_taxEquiv.csv` (EN and FR) updated with a new `vatExemptionReason_code` column
linking each tax equivalence rule to the appropriate exemption code.

--- Migration script ---

-- Create VatExemptionReason table
CREATE TABLE account_vat_exemption_reason (
  id                  BIGINT NOT NULL,
  archived            BOOLEAN,
  import_id           CHARACTER VARYING(255),
  import_origin       CHARACTER VARYING(255),
  process_instance_id CHARACTER VARYING(255),
  version             INTEGER,
  created_on          TIMESTAMP(6) WITHOUT TIME ZONE,
  updated_on          TIMESTAMP(6) WITHOUT TIME ZONE,
  attrs               JSONB,
  code                CHARACTER VARYING(255) NOT NULL,
  name                CHARACTER VARYING(255) NOT NULL,
  note                TEXT NOT NULL,
  created_by          BIGINT,
  updated_by          BIGINT,
  CONSTRAINT account_vat_exemption_reason_pkey PRIMARY KEY (id),
  CONSTRAINT uk_45cls6n7anyc3uvtlrk30qwsg UNIQUE (import_id),
  CONSTRAINT uk_mmety0ylwddkkoouqdjj2bweg UNIQUE (code),
  CONSTRAINT fk_rj551obg6gydoq5rqbotlspqj FOREIGN KEY (created_by) REFERENCES auth_user(id),
  CONSTRAINT fk_hntwiq8h6xox2gwgj1p5hcw8b FOREIGN KEY (updated_by) REFERENCES auth_user(id)
);
CREATE INDEX account_vat_exemption_reason_name_idx ON account_vat_exemption_reason (name);

-- Add vatExemptionReason column to TaxEquiv
ALTER TABLE account_tax_equiv
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_9oarhmr8lmiuk22aaum7mv1cr
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to FiscalPosition
ALTER TABLE account_fiscal_position
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_9gk5x59ubme5j4ah5767nxq04
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to Partner
ALTER TABLE base_partner
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_kdtmpwgucpdl237qmd7qmbsud
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to InvoiceLine
ALTER TABLE account_invoice_line
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_8iumyh08vva5e12ghetgvrbtp
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to InvoiceLineTax
ALTER TABLE account_invoice_line_tax
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_2qn28jl8wurud5ab05b11na99
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to SaleOrderLine
ALTER TABLE sale_sale_order_line
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_pi3ws18w8qw11iuc9worbw7vp
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to SaleOrderLineTax
ALTER TABLE sale_sale_order_line_tax
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_5sa3d2cd74unv4tpu9ga77nei
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to PurchaseOrderLine
ALTER TABLE purchase_purchase_order_line
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_ssmlm5sg6syiqma2q9el7usao
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

-- Add vatExemptionReason column to PurchaseOrderLineTax
ALTER TABLE purchase_purchase_order_line_tax
  ADD COLUMN IF NOT EXISTS vat_exemption_reason BIGINT,
  ADD CONSTRAINT fk_98soi4hx4knmlr57865ea152y
    FOREIGN KEY (vat_exemption_reason) REFERENCES account_vat_exemption_reason(id);

---

- AccountConfig: New field defaultInvoiceCategory.
- Invoice: new field invoiceCategory, computed according to invoice lines product type.
- AccountConfig: modified typeList mechanism (in InvoiceProductStatement) to use new selection.
- Invoice: deleted invoiceProductStatement and replaced it by a new mention in invoiceNoteList with code 'REG'.
Script to run : 
ALTER TABLE account_account_config
  ADD COLUMN IF NOT EXISTS penalty_rate_note TEXT,
  ADD COLUMN IF NOT EXISTS default_invoice_category_select VARCHAR(255);

ALTER TABLE account_invoice
  ADD COLUMN IF NOT EXISTS invoice_category_select VARCHAR(255);

ALTER TABLE base_company
  ADD COLUMN IF NOT EXISTS legal_information VARCHAR(255),
  ADD COLUMN IF NOT EXISTS legal_form_and_capital VARCHAR(255);

UPDATE account_invoice_product_statement SET type_list = 'goods' WHERE type_list = 'storable';
UPDATE account_invoice_product_statement SET type_list = 'services' WHERE type_list = 'service';
UPDATE account_invoice_product_statement SET type_list = 'mixed' WHERE type_list = 'storable,service';
UPDATE account_invoice_product_statement SET type_list = 'mixed'
WHERE type_list LIKE '%storable%' AND type_list LIKE '%service%' AND type_list != 'mixed';

UPDATE account_account_config
SET default_invoice_category_select = 'mixed'
WHERE default_invoice_category_select IS NULL;

UPDATE account_invoice i
SET invoice_category_select = 'goods'
WHERE i.status_select IN (2, 3)
  AND i.invoice_category_select IS NULL
  AND EXISTS (
    SELECT 1 FROM account_invoice_line il WHERE il.invoice = i.id
  )
  AND NOT EXISTS (
    SELECT 1 FROM account_invoice_line il
    LEFT JOIN base_product p ON il.product = p.id
    WHERE il.invoice = i.id
      AND (p.product_type_select != 'storable' OR il.product IS NULL)
);

UPDATE account_invoice i
SET invoice_category_select = 'services'
WHERE i.status_select IN (2, 3)
  AND i.invoice_category_select IS NULL
  AND EXISTS (
    SELECT 1 FROM account_invoice_line il WHERE il.invoice = i.id
  )
  AND NOT EXISTS (
    SELECT 1 FROM account_invoice_line il
    LEFT JOIN base_product p ON il.product = p.id
    WHERE il.invoice = i.id
      AND (p.product_type_select != 'service' OR il.product IS NULL)
  );

UPDATE account_invoice i
SET invoice_category_select = ac.default_invoice_category_select
FROM account_account_config ac
WHERE ac.company = i.company
  AND i.status_select IN (2, 3)
  AND i.invoice_category_select IS NULL
  AND ac.default_invoice_category_select IS NOT NULL
  AND EXISTS (
    SELECT 1 FROM account_invoice_line il WHERE il.invoice = i.id
);

CREATE SEQUENCE IF NOT EXISTS account_invoice_note_seq START WITH 1 INCREMENT BY 1;
SELECT setval('account_invoice_note_seq',
  GREATEST((SELECT COALESCE(MAX(id), 0) FROM account_invoice_note) + 1, 1), false);

INSERT INTO account_invoice_note (id, version, invoice, invoice_note_type, note, created_on)
SELECT
  nextval('account_invoice_note_seq'),
  0,
  i.id,
  nt.id,
  i.invoice_product_statement,
  NOW()
FROM account_invoice i
CROSS JOIN account_invoice_note_type nt
WHERE nt.code = 'REG'
  AND i.status_select = 3
  AND i.invoice_product_statement IS NOT NULL
  AND i.invoice_product_statement != '';

ALTER TABLE account_invoice
  DROP COLUMN IF EXISTS invoice_product_statement;

#### Bank Payment

During bank reconciliation validation, lines with a posted number (postedNbr)
but no associated move line were not marked as posted (isPosted) and were
incorrectly blocked by the incomplete line check.

The ending balance was also miscalculated for these lines, as their
credit/debit amounts were ignored when no move line was linked.

Additionally, when a move line is reconciled without a bank statement line,
the reconciled amount on the move line is now correctly set.

#### Cash Management

- CashManagementModule: Added binding of OpportunitySaleOrderSupplychainServiceImpl to OpportunitySaleOrderCashManagementServiceImpl.

#### Production

ManufOrderStockMoveService: added finishInStockMoves, finishOutStockMoves, partialFinishIn, partialFinishOut methods.
CostSheetService: added two computeCostPrice overloads accepting an overrideProducedQty (used by ManufOrder finish when OUT moves are still planned) and an additional pair of excludedConsumedLineIds / excludedProducedLineIds sets. The exclusion sets complement the date-based filter on previousCostSheetDate (which has off-by-one semantics) so the cost sheet stays strictly batch-specific even when partial and final finishes happen on the same day.
ManufOrderWorkflowServiceImpl: constructor now requires UnitConversionService.

---

In `SaleOrderLineBomSyncServiceImpl`, replaced `AppSaleRepository` with `AppSaleService` in the constructor.

#### Stock

Constructor of `InventoryService` now requires a `ProductCompanyService`.

---

- StockLocationUtilsService: removed methods `getStockLocationValue(StockLocation)` and `getStockLocationValue(Long, Long)`.

Script to run:
DELETE FROM meta_action
WHERE name = 'action-stock-location-method-set-stock-location-value';

## [8.5.16] (2026-04-16)

### Fixes
#### Base

* Role: fixed the form view not properly extending axelor-core view.
* Birt template config line: removed remaining data init.
* Permission assistant: fixed invalid imported permissions when the condition is left empty.
* Company: removed non-existing fields from demo data.
* Partner: block save when registration code is required for companies but empty.
* REST API: fixed an issue where some unauthorized actions were not blocked correctly.
* Base: fixed active company, trading name and active project quick menus displaying items in random order instead of alphabetical.
* Product: fixed duplicating a product copies price list content into existing price lists.
* Update Axelor Open Platform to 7.4.10

#### Account

* Accounting report type: fixed missing company records in demo data.
* Account: fixed payment session eligible terms including incompatible payment mode types.
* Mass entry: fixed error when trying to delete a move of type mass entry.
* FEC Import: fixed missing currency on imported moves when Idevise column is empty.
* Accounting report: fixed Aged balance report to use only validated invoice payments.
* Invoice: fix VAT system forced to payment on advance payment invoice tax lines.
* Accounting chart: fixed FRA_PCG tax import leaving activeTaxLine null due to incomplete importIds in account_tax.csv.
* Accounting situation: Fix missing debt recovery field on partner.
* Invoice: fixed company bank details not being auto-filled when selecting a factorized customer.
* Analytic: fixed analytic percentage validation bypass when saving a move in edit mode.
* Account: fixed NPE when sorting invoices with null date or id in notification process.
* Invoice : fixed VAT on advance payments are not included in cash VAT declaration report.
* Invoice term: fixed NPE on invoice term payment update when invoice term is not linked to an invoice.
* Payment session: fixed incorrect total displayed and compensation not applied with Bank Order Confirmation trigger.
* Invoice term: fixed Send notify email button not opening the email wizard on PFP form views.
* PFP: fix partial validation not creating a new invoice term when validated from the invoice term view.
* Account: fixed wrong designation on the BIRT report from draft credit note.
* Payment condition: added help on isFree field.
* Payment mode: fixed payment mode import files by removing reference to the removed invoiceLabel field.

#### Bank Payment

* Bank order: fixed impossible to cancel a bank order if the associated payment session has a refund.

#### Budget

* Budget: fixed mismatch between Realized with/without PO form amounts and listing filters.

#### Cash Management

* Forecast dashboard: fix chronological ordering of months across years in 'chart.forecast.in.out.total' chart.
* Forecast recap: apply payment terms on purchase and sale orders.
* Forecast recap: added non-blocking warning when overlapping forecast recaps/reports are detected for the same company, period and bank details.

#### Contract

* Contract: fixed error when 'Only invoice consumption before Invoice period end Date' is enabled and 'Periodic Invoicing' is disabled while invoicing contract.
* Contract: added validation to prevent the first period end date from being earlier than the supposed activation date.
* Contract: display the invoice moment field regardless of the automatic invoicing field.

#### CRM

* Prospect: fixed lost conversion error.
* Partner: fixed partner merge issue when duplicated partner is having events.

#### GDPR

* GDPR Request: fixed duplicate rows generated in CSV export due to collection fields.

#### Human Resource

* Expense: show the payment button on expense with company card.

#### Production

* Manufacturing order: fixed outsourced produced stock moves targeting the wrong stock location.
* Production: fixed automatic production order not generated for sale order lines created via product configurator.
* Sale order: fixed sublines being cleared when changing supply method on a sale order line without a bill of material.
* Production: fixed consume in stock moves button not working when consuming products by operation phase.
* Production: fixed LazyInitializationException when confirming sale order with automatic manufacturing order planning enabled.
* Sale order: fixed NPE error when adding a pack while editable tree view is activated.
* Production: fixed an error when creating a new consumed product from a manufacturing order.
* Production: fixed an issue where the real quantity could be changed on service product lines linked to a subcontracting purchase order.
* Configurator: fixed old bill of material not being deleted when regenerating a product.

#### Project

* Project: fixed dashboard tasks button label to 'View all tasks'.

#### Purchase

* Purchase order: fixed trading name field being read-only in the outsourcing purchase order.

#### Quality

* Quality: fixed EN demo-data import error on QIResolutionDecision.

#### Sale

* Sale order: fixed stock allocation sale order line duplication issue.
* Sale order: fixed freight carrier mode and carrier partner not copied from partner on sale order creation.
* Partner: fixed archived customers/prospects displayed on the map.
* Sale order: fixed deliveryAddressStr not recomputed on save when address content changes.
* Dashboard: fixed chart labels for translated select values.
* Sale order: fixed unnecessary Mapper.toMap usage on sale order line change.

#### Stock

* Stock location: changed stock location value from transient to formula field.
* Product: fixed quantity for external stock location in stock chart in product form view.
* Stock: refresh stock move availability badge after line update.
* Stock move: fixed an error when changing a stock move line type to title.
* Stock: fixed NPE on fromStockLocation when duplicating stock move.

#### Supply Chain

* Purchase order: fixed missing translation on cancel reason error message.
* Timetable: fixed error while generating an invoice from the menu form, when the timetable is not related to the order.
* MRP: fixed calculation staying stuck in started status when an error occurs.
* Supplychain: invoices generated from a stock move of a purchase order are now correctly generated with the purchase order and advance payments of the purchase order.
* Sale order: fixed delivery state on lines not initialized after order confirmation when automatic stock move generation is disabled.


### Developer

#### Base

Several REST controllers now execute their SecurityCheck chain correctly before continuing.

Custom code or integrations that relied on these endpoints succeeding despite missing access rights
will no longer work after this fix.

If a custom process was incorrectly using these API flows without the required permissions,
it must be updated to grant the proper access rights or to call the process with an authorized user.

#### Account

- InvoicePaymentMoveCreateServiceImpl and InvoicePaymentMoveCreateServiceImpl consturctors are updated to introduce MoveLineTaxService

---

-- migration script
DELETE FROM meta_action WHERE name = 'action-invoice-term-attrs-set-initial-pfp-amount';

#### Production

SaleOrderLineProductionService added to ConfiguratorServiceProductionImpl constructor.

---

Added action-stock-move-line-group-real-qty-onchange override in axelor-production StockMoveLine views.

#### Supply Chain

- MrpService.saveErrorInMrp(Mrp, Exception) signature changed to saveErrorInMrp(Mrp, Throwable).
- MrpServiceImpl.call() now throws Exception instead of AxelorException.
- MrpServiceImpl.onRunnerException(Exception) signature changed to onRunnerException(Throwable).
- MrpJob.runCalculationWithExceptionManagement(Mrp) now throws Exception instead of AxelorException.

---

Added InvoiceService in the StockMoveInvoiceBudgetServiceImpl constructor

## [8.5.15] (2026-04-02)

### Fixes
#### Base

* Tag: fixed tag domain not filtering by trading name.
* Partner: fixed IBAN validation not enforced on supplier and customer forms.
* Address: fixed possible npe on save of address.
* Address: fixed actionPanel visiblity when creating new record.

#### Account

* Payment session: fixed session total amount decreasing after validation with compensation.
* Accounting entries imported from FEC files now normalize negative debit or credit values.
* Payment voucher: fixed moves with 'ignore in debt recovery' not appearing in invoice terms retrieval.
* Accounting report: fixed general balance report displays empty account name and code for moves at new status.
* Accounting report: fixed domain filtering on journal, account and partner fields for custom multi-company reports.
* Invoice: fixed 1 cent gap between reverse charge tax lines.
* Invoice: fixed tax total computation difference with sale order in ATI mode.
* Invoice/Order: fixed warning message wrongly displayed when no tax is needed.
* Accounting entries: fixed the imported amount in currency during FEC imports.
* Invoice term: fixed missing move line link when creating a new invoice term on a ventilated invoice.
* Period: improved anomaly management during the close process so that moves failing validation are reported instead of blocking the entire closure.
* Invoice chart: fixed the turn over displayed on chart 'Customer Turnover history by month (on invoices)' which wrongly includes end of pack line when show total is true.

#### Bank Payment

* BankReconciliation: fixed ending balance computation to use currency amount instead of debit/credit when reconciling in a foreign currency.
* Move: added a warning when move lines are linked to a validated bank reconciliation.
* Bank order: fixed an issue where bank order file was accessible via DMSFile.
* Accounting report / Bank reconciliation statement: fixed bank statement lines not displayed on the report when issued from a csv bank statement.

#### Budget

* Budget: fixed the duplicated budget imputation when adding a budget on move linked to an invoice.

#### Cash Management

* Forecast recap: always apply estimated duration and payment condition on orders.

#### Contract

* Contract version: fixed duration selections to exclude unrelated values.
* Contract: fixed contract lines order not preserved on new version creation.

#### CRM

* Catalog: fixed an issue where the email form was not displayed after sending an email from a catalog.

#### Human Resource

* Expense: fixed kilometric distance counter reset and wrong rate bracket applied after reimbursement.
* Timesheet: fixed editor labels not being translated.
* Timesheet: fixed missing New and Delete buttons in the timesheet line editor.
* Project planning time: fixed synchronization issue between project planning time and calendar event.

#### Production

* Production: fixed wrong negative WAP calculation on manufacturing order finish after partial finish.
* Production: fixed an issue where using 'Consume in stock moves' on a Manufacturing Order could also realize finished-product stock moves.
* Production: fixed machine charge dashboard percentage precision by using seconds instead of truncated minutes.
* Sale order: fixed an error occurring when personalizing bill of material from sale order.
* Sale order: fixed operation quantity returning 0 for semi-finished product when exploding multi-level BOM.
* Manufacturing order: fixed an issue where cost sheet generated had a wrong status.
* Production: fixed circular self-injection of BillOfMaterialService in BillOfMaterialServiceImpl.
* Stock details by product: fixed projected stock not showing manufacturing order component consumptions.
* Cost sheet: fixed human resource cost not scaled by number of cycles when using per-hour cost type.
* Production: fixed wrong stock move line generation in operation order when updating planned quantity.

#### Purchase

* Purchase order: fixed trading name field being read-only when the purchase order was generated from a call for tenders.
* Purchase order lines: fixed the slowdown when selecting a product.

#### Quality

* Quality control / Quality Alert: fixed inconsistent date issue.

#### Sale

* Sale order: improved performance when generating report with large database.
* Configurator: fixed unique constraint violation when importing a configurator with numeric attribute names.
* Sale: fixed circular self-injection of ProductRestService in ProductRestServiceImpl.
* Sale: optimized margin computation by caching considerZeroCost flag outside loops.
* Configurator: fixed product code being overwritten on sale order line regeneration.

#### Stock

* Mass stock move invoicing: fixed partial stock move invoicing.
* Tracking number: fixed the display of available qty when selecting a tracking number from a stock move line with a child stock location.

#### Supply Chain

* Birt: fixed missing currency unit display on unit price and tax table columns in sale order, invoice, and purchase order reports.
* Sale/Purchase order: fixed advance payment invoice generated with multiple lines instead of a single one in case of same taxes.
* Sale/Purchase order: fixed invoiced amount not cumulating when ventilating multiple invoices.
* Stock move: fixed missing fiscal position on invoices generated from direct stock moves and backorders.
* Stock move: fixed an error preventing realization of a stock move with reserved sale order lines.


### Developer

#### Base

TagService#getTagDomain now takes an additional TradingName parameter.

#### Account

Changed the ImportMoveFecServiceImpl constructor, replacing the MoveLineToolService by ImportMoveLineAmountService

---

- PeriodServiceAccountImpl: added TraceBackRepository in constructor.
- PeriodServiceAccount: added new public methods getMoves(), getAnomalyCount(), and getAnomalies(String moveIds, int anomalyCount).
- MoveValidateService: changed accountingMultiple(Query<Move>) return type from void to Pair<List<Move>, Integer>.

#### Bank Payment

Added BankReconciliationLineRepository as parameter in the MoveAttrsBankPaymentServiceImpl constructor

#### CRM

- CatalogService: changed sendEmail(Catalog, Template, List<Partner>) return type from void to Message.

#### Production

`ManufOrderStockMoveService.updatePrices(ManufOrder, BigDecimal)` has been removed.
It is replaced by `updatePrices(ManufOrder, BigDecimal, Set<Long> stockMoveIds)`, which only
processes the outgoing stock moves whose IDs are provided. This prevents re-processing stock
moves already realized in previous partial finishes, which could cause a negative WAP.
Client overrides of the old method must be migrated to the new signature.

---

Changed some OperationOrderChartServiceImpl method's names.
- calculateNumberOfMinutesPerHour in calculateNumberOfSecondsPerHour
- getNumberOfMinutesMachineUsedTotal in getNumberOfSecondsMachineUsedTotal
- getNumberOfMinutesPerDay in calculatePercentagePerDay
- calculateMinutes in calculateSeconds

---

Added UnitRepository to BomLineCreationServiceImpl constructor.

---

Constructor of `OperationOrderStockMoveServiceImpl` has two new parameters:
`StockMoveProductionService stockMoveProductionService`,
`OperationOrderService operationOrderService`

#### Purchase

Changed the SupplierCatalogServiceImpl constructor to use AppBaseService appBaseService and inject SupplierCatalogRepository.

#### Sale

sale_order_line_proc was using a CASE which prevented PSQL to use index 'sale_sale_order_line_sale_order_idx'. So it was scanning the entire table and then filtering it in memory. Changed to a UNION ALL to permit the use of indexes. The rptdesign file needs to be replaced in the SaleOrder PDF BirtTemplate to get these changes.

#### Stock

Added SupplyChainConfigService and StockMoveRepository as parameter in StockMoveMultiInvoiceServiceImpl constructor

---

Added StockLocationLineFetchService as parameter in the StockMoveLineStockLocationServiceImpl constructor

## [8.5.14] (2026-03-19)

### Fixes
#### Base

* Update Axelor Open Platform to 7.4.9
* Demo data: added missing weight unit conversions (kg to g, kg to mg) in English CSV.
* Partner: fixed address created via API SIRENE not appearing on reports.
* Update studio dependency to 3.5.6

#### Account

* Accounting config template: fixed sequences not being linked to journals when importing chart of accounts for a new company.
* Move line: ensure partner is required in grid view when account uses partner balance, consistent with form view.
* Move: fixed tax validation exception raised when reversing a move with reverse charge tax.
* Move line: fixed vatSystemSelect readonly condition on tax account change.
* Reconcile: fixed reconciliation of tax move lines when partner is not set on OD moves.
* Use the account config of the company in actions
* Move: fixed Generate tax lines button visible for incompatible functional origins.
* Payment session: fixed bill of exchange session with credit note compensation losing remaining invoice term amount.
* Invoice: fixed the financial discount account configuration error on payment when no financial discount is used.
* Move/InvoiceTerm: fixed due date propagation for multiple invoice terms when editing move line due date.
* Invoice: hide the invoice terms panel on advance payment invoice view.
* Move: added a warning message when the move comes from an invoice.

#### Bank Payment

* Bank reconciliation: improved automatic reconciliation performance.
* Bank Order: fixed SEPA file generation to use company currency amount instead of bank order amount in InstdAmt.
* Payment session: fixed payment moves not generated when auto-confirm bank order is enabled with bank order confirmation accounting trigger.

#### Budget

* Sale order: Improved action 'action-budget-sale-order-method-fill-budget-str'

#### Contract

* Contract: fixed prorata ratio computation when invoicing period is shorter than invoicing duration.

#### Human Resource

* Timesheet line: fixed activity error when product is not passed.
* Expense: fixed payment move not being generated immediately when the payment mode uses bank order with immediate accounting trigger.
* Timesheet: fixed missing product field in lines generation wizard when activity is disabled.
* Employee: fixed employee planning button being displayed when axelor-business-production module is not installed.
* Expense type: fixed an error when creating an expense product while product codes are generated from categories.
* Timesheet: fixed wrong computation of timesheet lines generated from leaves for half days.
* ProjectTask/Planning: added sprint planning management on budgeted time change in planning panel

#### Production

* Manufacturing order: fixed consume stock moves not generated for operation orders when consumption is managed per operation.
* Sale order / Prod process: fix NPE when BoM has no production process.
* Manuf order: fixed error when planning an order that has no operations.
* Sale order line: fixed NPE when changing bill of material outside of tree-editable view.
* Manufacturing order: fixed an error when merging manufacturing orders with automatic planning after merge enabled.
* Outsourcing purchase orders: fixed supplier selection to only show subcontractors.
* MRP: fixed NPE during CBN process when bill of material or production process is missing.
* Manufacturing order: fixed work center change on operation order.
* Manufacturing order: fixed incorrect subcontracting cost and unit price on outgoing stock move during partial finish.
* Cost sheet: fixed inconsistent human cost valuation during final production cost calculation.
* Manufacturing Order: fixed incorrect unit price computed on outgoing stock move when produced quantity differs from planned quantity.
* Manuf order: fixed an issue where planning a manufacturing order generated multiple consumed stock move lines per tracking number when the bill of materials used a different unit than the product's stock unit.
* Cost sheet: fixed produced ratio when production is declared multiple times on the same day.
* Sale order: fixed an issue where sub-lines of 3rd level and beyond were not generated when selecting a product with a multi-level BOM.
* Production process: fixed number of decimals digits for BOM not taken into account while managing consumed product on phases.

#### Project

* Project: removed invoicing config booleans from project form.
* Project: made custom field type readonly when already used on existing tasks, and reset selection when changing to a non-select type.
* Project: fixed custom field selection items not being saved after initial creation.
* Project task: fixed the issue with the start date when a task is created using a task template that has a delay to start.

#### Purchase

* Message: added purchase order in related to selection.

#### Sale

* Sale order: fixed global discount calculation when sale order has total tax included.
* Partner: fixed error on customer form when sales product has null name.
* Sale order: fixed recalculate prices resetting unit and WT prices to zero when editable tree is enabled.
* Sale order: fixed reserved quantity not aligned with order line quantity when generating sale order from cart.
* Cart: filtered product selection to only show sellable products.

#### Stock

* Stock move: fixed availability status computed on expected quantity instead of real quantity.
* StockMove/StockLocation : fixed the future quantity error when using the split tracking number configuration
* Tracking number: fixed perishable and warranty settings not being pre-filled when manually creating a tracking number from a stock move line.
* Inventory: fixed an error occurring when exporting an inventory with lines having no real quantity filled in.
* Sequence: fixed invalid codeSelect values in demo data CSV preventing import of tracking number sequences and accounting report sequence.
* Stock move: fixed future qty computation to use expected qty instead of real qty.

#### Supply Chain

* Stock move: fixed the currency when creating a stock move from a purchase or sale order.
* Stock move: fixed error when opening a stock move with no linked sale or purchase orders.
* Supply chain: fixed demo data import failure caused by empty interco status select fields in AppSupplychain CSV.
* Sale order line: fixed an issue where duplicating a line would copy its delivery and invoicing state.

#### Intervention

* Intervention: fixed error when generating an intervention from a contract when the intervention type is configured to automatically generate a customer request.


### Developer

#### Base

PartnerGenerateServiceImpl constructor now takes an additional AddressRepository parameter.

#### Human Resource

TimesheetLineGenerationService.generateLines() now takes an additional boolean showActivity parameter.

---

Added LeaveRequestPlanningService and WeeklyPlanningService in the LeaveRequestComputeLeaveHoursServiceImpl constructor

#### Production

Changed constructor of `OperationOrderPlanningCommonService`: added `OperationOrderStockMoveService` parameter.

---

`CostSheetServiceImpl` constructor now requires an additional `StockMoveLineRepository` parameter.

#### Project

Script to remove the unused action : 
"DELETE FROM meta_action WHERE name = 'action-project-record-manage-timespent-reset-values';

#### Sale

- Replaced AppBaseService and AppSaleService with ProductSaleDomainService in SaleOrderLineDomainServiceImpl constructor.

#### Stock

- Added StockMoveService to the StockMoveLineServiceImpl constructor.
- Added StockMoveService to the StockMoveLineServiceSupplychainImpl constructor.
- Added StockMoveService to the StockMoveLineProductionServiceImpl constructor.

## [8.5.13] (2026-03-05)

### Fixes
#### Base

* Map: fixed an issue where filling in the 'PO Box' field in a customer address prevented the map from being displayed.
* Partner: added value translations for all fields to get field name in user language in search.

#### Account

* Deposit slip: fixed PDF regeneration after BIRT template update.
* Payment session: fixed payments not being generated after user confirms expired financial discount warning.
* Invoice: fixed wrong invoice term calculation on change of partner with different fiscal position.
* Move line query: fixed unreconcile process displaying move lines with no reconcile.
* Payment session: fixed bill of exchange validation when session contains isolated refunds or invoice terms with prior partial payments.
* Invoice: fixed price computation in A.T.I. invoice.
* Sale order: fixed third-party payer partner not set when generating an invoice from a sale order.
* Account: fixed payment session validation with credit notes (non-LCR) leaving incorrect payment amounts on invoice terms.
* Invoice: fixed note display on invoice report.
* Reconciliation: fixed thresholdDistanceFromRegulation not taken into account when reconciling more than 2 move lines, and fixed RECONCILE_BY_AMOUNT proposing unbalanced sets.
* Pfp menu: fixed domain filter when origin date is missing on supplier invoices.

#### Bank Payment

* Bank order: fixed duplicate file upload when generating bank order file.
* Bank reconciliation: fixed wrong starting balance when splitting reconciliation into multiple sessions.
* Bank statement line: fixed bank statement line print wizard.
* Invoice term: fixed the issue in bank payment on form view override.

#### Budget

* Budget : fixed issue where realized with po is not imputed when using invoice generated from stock move of sale/purchase order.

#### Contract

* Contract: fixed analytic move lines forecast type incorrectly set to order forecast instead of contract forecast.
* Opportunity: fixed the issue in contract on form view override.
* Contract: fixed an error that could occur when invoicing contracts in batch with high volume.

#### Fleet

* Vehicle: fixed inconsistency between list view and form view on vehicle contract.

#### GDPR

* GDPR: fixed erasure failing on OneToMany fields without mappedBy.

#### Human Resource

* Project task: fixed an error when searching sprints from project task due to incorrect context casting.
* Expense: fixed distance computation in certain cases.
* Expense: fixed the empty check on analytic move lines during expense ventilation.
* Timesheet: fixed the order of timesheet lines generated from the expected planning.
* Timesheet line: fixed project task not being cleared when changing the project.

#### Maintenance

* BOM/Prod process: fixed missing status change button for bill of material and production process.

#### Marketing

* Marketing: added English demo data translations.

#### Production

* Product: not setting purchasable to true by default when creating a new product from manufacturing menu entry.
* Manuf order: fixed stock move generation when updating planned quantity.
* Manuf order: fixed an issue where child manufacturing orders did not appear in the children MO dashlet when multi-level planning generated more than one level of depth.
* Prod process line: fixed an error when adding consumed products on an unsaved prod process line.
* Operation order: fixed NPE on planned end with waiting date when prod process line is null.
* Manuf order: fixed an error occurring when clearing the cancel reason field in the cancellation popup.
* Manufacturing order: fixed a blocking error when updating planned or real quantities with consumption on operation.
* Sale order: fixed NPE when confirming sale order with production order having no manuf orders.
* Manuf order: fixed an error occurring when finishing a manufacturing order with operation containing stock moves.
* Prod process: fixed the product display when the isEnabledForAllProducts boolean is set to true.
* Manufacturing: fixed the planning failure that occurred on subcontracted manufacturing orders.
* Sale order: fixed duplicated sale order line details for semi-finished BOM components in editable tree mode.
* Manuf order: fixed creation of unusable manuf order and blocking at planned status in multi level planning.

#### Project

* Implemented security check on task removal from project.

#### Purchase

* Purchase order: fixed max purchase price computation.
* Purchase order line: fixed an error when changing unit in certain cases.
* Purchase request: fixed auto completion of trading name on creation of request.

#### Quality

* Quality control: fixed display of quality corrective action.

#### Sale

* Sale order: fixed price recomputation when editable tree is enabled.
* Price list line: fixed decimal digits in amount and min qty.
* Sale order: fixed wrong discount value with A.T.I configuration is enabled.

#### Stock

* Stock: fixed decimal points for different views.
* Stock move: fixed the issue with reserved quantity management for partial supplier arrivals.
* Stock move: removed control on receipt for stock move line with no quantity.
* Stock move: fixed purchase tracking splits for manual tracking assignment.
* Stock move: fixed wrong address mapping when selecting a partner on incoming stock move.
* Stock correction: fixed the error message related to the tracking number check.
* Stock move: fixed stock apis' total without tax calculation.
* Stock move line: fixed available quantity not displayed when selecting a tracking number from consumed products.
* Stock location: fixed performance issue causing slow grid loading.

#### Supply Chain

* MRP: fixed an error occurring when generating manufacturing proposals.
* Invoice: fixed error in invoice generated from stock move.
* Demo data import: fixed errors occurring when importing supplychain demo data.
* Stock move: fixed stock moves generation with tracking number from sale order.
* Declaration of exchanges: fixed filter on stock move displayed.
* Sale order: fixed subscription sale orders are completed while invoices are still to be generated.
* Purchase order: fixed an error when cancelling planned stock moves while editing an order.
* Invoice: fixed duplicated external reference when invoicing multiple stock moves from the same order.
* Stock reservation: requested reserved quantity is now based on expected quantity instead of real quantity.
* Purchase order: fixed an error occurring when generation stock move with product controlled at reception.


### Developer

#### Account

- Changed InvoiceTermReplaceService.replaceInvoiceTerms parameters from 
(invoice, newInvoiceTermList, invoiceTermListToRemove) to (invoice, newInvoiceTermList, invoiceTermListToRemove, paymentSession)

---

Added PartnerAccountService to SaleOrderInvoiceServiceImpl and services extending it.

#### Bank Payment

-- migration script

-- Step 1: fix starting_balance and ending_balance for validated reconciliations
-- ending = bsl_initial + cumulative SUM(move line deltas), starting = same without current rec
WITH
reconciliation_data AS (
    -- move line delta per validated reconciliation; rn=1 marks the first in each bank_details group
    SELECT
        br.id,
        br.bank_details,
        br.currency,
        br.bank_statement,
        br.include_other_bank_statements,
        ROW_NUMBER() OVER (PARTITION BY br.bank_details ORDER BY br.id) AS rn,
        COALESCE(
            SUM(
                CASE
                    WHEN co.currency IS DISTINCT FROM br.currency THEN ml.currency_amount
                    ELSE ml.debit - ml.credit
                END
            ),
            0
        ) AS ml_delta
    FROM bankpayment_bank_reconciliation br
    LEFT JOIN base_company co ON co.id = br.company
    LEFT JOIN (
        SELECT DISTINCT bank_reconciliation, move_line
        FROM bankpayment_bank_reconciliation_line
        WHERE move_line IS NOT NULL
    ) brl ON brl.bank_reconciliation = br.id
    LEFT JOIN account_move_line ml ON ml.id = brl.move_line
    WHERE br.bank_details IS NOT NULL
      AND br.status_select = 2
    GROUP BY br.id, co.currency
),
initial_bsl AS (
    -- initial bank statement balance for the first validated reconciliation per bank_details
    SELECT
        rd.bank_details,
        (
            SELECT bsl.credit - bsl.debit
            FROM bankpayment_bank_statement_line_afb120 bsl
            JOIN bankpayment_bank_statement bs ON bs.id = bsl.bank_statement
            JOIN bankpayment_bank_statement br_bs ON br_bs.id = rd.bank_statement
            WHERE bsl.bank_details = rd.bank_details
              AND bsl.currency = rd.currency
              AND bs.status_select = 2
              AND bsl.line_type_select = 1
              AND (
                  (rd.include_other_bank_statements = false AND bsl.bank_statement = rd.bank_statement)
                  OR
                  (rd.include_other_bank_statements = true AND bs.bank_statement_file_format = br_bs.bank_statement_file_format)
              )
            ORDER BY bsl.operation_date ASC, bsl.sequence ASC
            LIMIT 1
        ) AS starting_balance
    FROM reconciliation_data rd
    WHERE rd.rn = 1
),
cumulative AS (
    SELECT
        rd.id,
        ib.starting_balance AS bsl_initial,
        SUM(rd.ml_delta) OVER (
            PARTITION BY rd.bank_details ORDER BY rd.id
            ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
        ) AS cumulative_ml,
        COALESCE(SUM(rd.ml_delta) OVER (
            PARTITION BY rd.bank_details ORDER BY rd.id
            ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING
        ), 0) AS prev_cumulative_ml
    FROM reconciliation_data rd
    JOIN initial_bsl ib ON ib.bank_details = rd.bank_details
)
UPDATE bankpayment_bank_reconciliation br
SET
    starting_balance = c.bsl_initial + c.prev_cumulative_ml,
    ending_balance   = c.bsl_initial + c.cumulative_ml
FROM cumulative c
WHERE br.id = c.id;

-- Step 2: fix starting_balance and ending_balance for non-validated subsequent reconciliations
WITH non_validated_data AS (
    SELECT
        br.id,
        (
            SELECT br2.ending_balance
            FROM bankpayment_bank_reconciliation br2
            WHERE br2.bank_details = br.bank_details
              AND br2.id < br.id
              AND br2.status_select = 2
            ORDER BY br2.id DESC
            LIMIT 1
        ) AS prev_ending,
        COALESCE(
            SUM(
                CASE
                    WHEN co.currency IS DISTINCT FROM br.currency THEN ml.currency_amount
                    ELSE ml.debit - ml.credit
                END
            ),
            0
        ) AS ml_delta
    FROM bankpayment_bank_reconciliation br
    LEFT JOIN base_company co ON co.id = br.company
    LEFT JOIN (
        SELECT DISTINCT bank_reconciliation, move_line
        FROM bankpayment_bank_reconciliation_line
        WHERE move_line IS NOT NULL
    ) brl ON brl.bank_reconciliation = br.id
    LEFT JOIN account_move_line ml ON ml.id = brl.move_line
    WHERE br.bank_details IS NOT NULL
      AND br.status_select != 2
      AND EXISTS (
          SELECT 1 FROM bankpayment_bank_reconciliation br2
          WHERE br2.bank_details = br.bank_details AND br2.id < br.id AND br2.status_select = 2
      )
    GROUP BY br.id, co.currency
)
UPDATE bankpayment_bank_reconciliation br
SET
    starting_balance = nvd.prev_ending,
    ending_balance   = nvd.prev_ending + nvd.ml_delta
FROM non_validated_data nvd
WHERE br.id = nvd.id;

#### Contract

-- script
UPDATE  account_analytic_move_line SET type_select = 4 WHERE contract_line IS NOT NULL AND type_select = 1;

#### Production

- `ManufOrderOutsourceServiceImpl` and `ManufOrderStockMoveServiceImpl` injects `StockMoveRepository`.

---

- Added SolDetailsBomUpdateService in the SaleOrderLineBomServiceImpl constructor

#### Sale

- Added SaleOrderLinePriceService and SaleOrderLineProductService to SubSaleOrderLineComputeServiceImpl constructor.
- Added new method updateSubSaleOrderLineList(SaleOrderLine, SaleOrder) in SubSaleOrderLineComputeService class.

## [8.5.12] (2026-02-19)

### Fixes
#### Base

* Scheduler: fixed batch origin not showing as 'Scheduled' for scheduler jobs.
* Partner price list: disabled '+' option on sale and purchase partner list.
* Partner: set the first bank account as default when none is selected.
* Partner: fixed copied partner keeping multiple related collections.

#### Account

* AnalyticMoveLine: Fix detached entity error on analytic move line reverse
* Payment voucher: cancel the payment voucher when reverse a payment move.
* Fixed asset: removed the possibility to update the fixed asset lines at draft status.
* Payment session: fixed infinite loop and refund reconciliation issues with isolated refunds
* Payment session: fixed error during validate process.
* Invoice: fixed mail settings when generating an invoice automatically.
* Invoice term: make due date editable on invoice term form.
* FEC import type: fixed missing XML bindings following the 'Allow to import FEC move lines with analytic'.
* Partner: fixed partner balance details domain to show correct move lines.
* Fixed assets: fixed disposal depreciation amount with degressive method and prorata temporis
* Partner: disabled account creation from accounting situation.
* Invoice term: fixed the calculation of paid amount when financial discount is not applied in payment session.
* Move line mass entry: disabled form view access to prevent error.
* Payment session: fixed email sent not saved in messages when a partner has no email address set.
* Payment voucher: fixed readonly condition of the confirm payment button.
* Mass entry: fixed the issue where mass entry move status is not updated after validation.
* Payment voucher: fixed payVoucherElementToPay update when selecting overdue moveline.

#### Bank Payment

* Bank statement file format: fixed the display of binding file for the concerned file format only.
* Bank reconciliation: fixed the description on generated moves to use the bank statement line description instead of the reconciliation name.

#### Budget

* Global budget: fixed the button 'Global budget commited lines' engaged with purchase order.
* Budget: fixed the calculation of firm gap on change the budget version.
* Invoice: fixed the duplication of budget distribution on invoice line after the move duplication.
* PurchaseOrder/Invoice: fixed budget repartition on partial invoicing.
* Purchase order: fixed performance issue while saving requested purchase order with budget.

#### Contract

* Contract: excluded consumption lines when duplicating a contract.

#### Human Resource

* Expense line: fixed error on selecting project task in expense line.
* Employee: moved typeSelect attribute of weeklyPlanning to production module.
* Employee: fixed employee status when leaving date is filled.
* Expense: fixed analytic axes not set when ventilating an expense.

#### Marketing

* Target list: fixed an error when opening partner/lead filters in readonly mode.

#### Production

* Operation order: fixed planned duration computation when changing planned end date.
* Tracking number search : empty lines in product field for tracking number search
* ManufOrderService: removed useless beans.get
* Manuf order: fixed error when starting a manufacturing order with stock moves realized on start.
* Bill of material: fixed component product filter to prevent infinite loop error.
* Production: fixed LazyInitializationException occurring on some actions in manuf order, purchase/sale order, stock.
* Manuf order: fixed error while updating planned dates.
* Product: fixed quantity used in bill of material panel in product form view.

#### Project

* Project: fixed the french translation for project sequence validation message.
* Project task: fixed inconsistency between the progress of parent and child tasks.

#### Purchase

* Purchase order: fixed the default type issue when supplier is also subcontractor.

#### Sale

* Sale order: fixed error when selecting trading name on merge sale order view.
* Sale order line: fixed pricing computation on sale order line.
* Cart: fixed performance issue when generating sale order from cart.
* Sale order line: fixed pricing scale in logs.
* Sale order: fixed NPE when the product account computed with the account management is null.

#### Stock

* Stock move: fixed available quantity and availability status when the move line unit differs from stock unit.
* Stock location: fixed empty location content printing for virtual stock locations.
* Inventory line: made stockLocation required.
* Stock location line: made unit readonly.
* Inventory: removed weird character from inventory form view.
* Inventory: fixed decimal quantity in export file.
* Stock move: fixed weighted average cost update on products when canceling moves at zero stock.
* Stock location: improved performance when fetching stock locations.
* Stock move line: fixed split by tracking number not accessible on stock move lines.

#### Supply Chain

* Sale order: fixed the value of 'Invoiced Amount (excl. tax)' in case of multi-order invoices.
* Sale order: fixes potential permissions issues when generating Purchase order from Sale order.
* Mass stock move invoicing: fixed domain to get filtered invoices when switching from form to grid view.
* Purchase order: fixed error when generating stock moves with lines having different stock locations or delivery dates.

#### Intervention

* Equipment: fixed invalid domain for linked interventions panel.


### Developer

#### Account

- Added PaymentVoucherCancelService in the MoveReverseServiceImpl constructor
- Added PaymentVoucherCancelService in the MoveReverseServiceBankPaymentImpl constructor
- Added PaymentVoucherCancelService in the MoveReverseServiceBudgetImpl constructor
- Added PaymentVoucherCancelService in the ExpenseMoveReverseServiceImpl constructor

#### Supply Chain

-- migration script to update amount_invoiced in Sale Order table

UPDATE sale_sale_order SaleOrder
SET amount_invoiced =
(
    CASE
      WHEN SaleOrder.currency <> Company.currency
       AND SaleOrder.company_ex_tax_total <> 0
      THEN SaleOrder.ex_tax_total *
          (
              (
                  COALESCE((
                      SELECT SUM(InvoiceLine.company_ex_tax_total)
                      FROM account_invoice_line InvoiceLine
                      JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
                      WHERE InvoiceLine.sale_order_line IN (
                          SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
                      )
                      AND Invoice.operation_type_select = 3
                      AND Invoice.status_select = 3
                  ), 0)
                  -
                  COALESCE((
                      SELECT SUM(InvoiceLine.company_ex_tax_total)
                      FROM account_invoice_line InvoiceLine
                      JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
                      WHERE InvoiceLine.sale_order_line IN (
                          SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
                      )
                      AND Invoice.operation_type_select = 4
                      AND Invoice.status_select = 3
                  ), 0)
              ) / SaleOrder.company_ex_tax_total
          )
      ELSE
          COALESCE((
              SELECT SUM(InvoiceLine.company_ex_tax_total)
              FROM account_invoice_line InvoiceLine
              JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
              WHERE InvoiceLine.sale_order_line IN (
                  SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
              )
              AND Invoice.operation_type_select = 3
              AND Invoice.status_select = 3
          ), 0)
          -
          COALESCE((
              SELECT SUM(InvoiceLine.company_ex_tax_total)
              FROM account_invoice_line InvoiceLine
              JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
              WHERE InvoiceLine.sale_order_line IN (
                  SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
              )
              AND Invoice.operation_type_select = 4
              AND Invoice.status_select = 3
          ), 0)
    END
)
FROM base_company Company
WHERE SaleOrder.company = Company.id;

## [8.5.11] (2026-02-05)

### Fixes
#### Base

* Partner : display address type on readonly mode.
* User: fixed the issue with the default value for 'Generate random password'.
* Update studio and message dependencies.
* App base: added demo data for 'Sequence increment timeout'.
* Company: fixed alternative logos not working properly.

#### Account

* Invoice: fixed credit note reconciliation with holdback invoices.
* Invoice/TaxLine : fixed the refresh tax account information into refresh vat system information.
* Invoice: fixed the display of the head office address in the BIRT report when the address position is set to 'right' in the printing settings.
* Invoice: fixed the issue where updating the generated move date removes the invoice term from the invoice.

#### Bank Payment

* Bank order: fixed the incorrect due date on direct debit bank orders.
* Payment session: fixed the order of bank order line creation and invoice term validation
* Bank order: fixed area D5 to accept alphanumeric values in the norm for cfonb160.
* Move: fix bank reconciliation impact when reversing and deleting moves.

#### Budget

* Budget: fixed demo data for budget key computation

#### CRM

* Opportunity: fixed partner domain to display only customers/prospects.

#### Human Resource

* Timesheet: fixed minutes calculation in timesheet line.
* Leave request batch: fixed an issue where cancellation email was sent instead of confirmation email
* App timesheet: fixed the form loading issue when there are thousands of timesheets.

#### Production

* Production order: fixed an error occurring when generating production order from sale order with auto plan option enabled.
* BOM printing: fixed priority sorting, sub-BOM indicator, and replaced ProdProcess column with BillOfMaterial
* Manufacturing: fixed wrong cost sheet calculation on partial and complete finish.
* Manufacturing order: fixed an error occurring when updating actual quantities or partially finishing
* BOM tree: fixed an incorrect quantity in multi-level BOM tree view.

#### Sale

* Sale order: fixed unit price calculation for 'Replace' price lists when quantity falls below the minimum quantity threshold.

#### Stock

* Stock move: fixed grid/form views for saleOrderSet and purchaseOrderSet.
* Stock Location : Remove page break on Birt report.
* Stock location: include virtual sub stock location in list when enabled.
* Inventory: fixed an issue with inventory validation during demo data import.
* Stock move line: fixed unit price change at qty change.
* Stock location: fixed valuation discrepancy between form view and financial data report.
* Stock move: fixed wrong reserved qty in stock move and stock details by product.
* Stock move: fixed an error occurring when splitting into 2 a stock move line without quantity.
* Stock move: fixed error when filling the real quantities.
* Stock move: fixed error when splitting a stock move into 2.
* Inventory: fixed validation creating empty internal stock moves.
* Stock move: added english titles for 'delayedInvoice' and 'validatedInvoice' button.
* Stock move: fixed unable to print picking order for stock move with large number of lines from form view.

#### Supply Chain

* Sale order/Purchase order: fixed an error occurring during advance payment generation with title lines.
* Stock move: fixed an error occurring when merging stock moves.
* Sale order: fixed delivered quantities after merging deliveries.
* Declaration of exchanges: fixed filter on stock move displayed.
* Sale order: fixed an error occurring when creating line if supplychain was not installed.
* App supplychain: added a warning message when both 'Generate invoice from sale order' and 'Generate invoice from stock move' are enabled to prevent double invoicing.


### Developer

#### Base

``` sql  

UPDATE studio_app_base SET sequence_increment_timeout = 5 WHERE COALESCE(sequence_increment_timeout, 0) < 1;

```

#### Account

- MoveDueService: new public method `getOrignalInvoiceMoveLinesFromRefund(Invoice invoice)` returning `List<MoveLine>` instead of single MoveLine.
- MoveExcessPaymentService: protected method `getOrignalInvoiceMoveLine(Invoice invoice)` renamed to `getOrignalInvoiceMoveLines(Invoice invoice)` and now returns `List<MoveLine>` instead of `MoveLine`.
- MoveCreateFromInvoiceServiceImpl: new protected method `isHoldbackMoveLine(MoveLine moveLine)` added.

---

- Added InvoiceTermRepository in the MoveLineInvoiceTermServiceImpl constructor

#### Bank Payment

MoveRemoveServiceBankPaymentImpl now injects BankReconciliationLineRepository to check
reconciliation links before blocking deletion.

## [8.5.10] (2026-01-22)

### Fixes
#### Base

* Partner: fixed the internal server error when creating a contact from a partner.
* Import: fixed the issue where imports clears the attachements folder.
* Sequence management: added missing French translations.
* Sequence: fixed an error occurring when saving a sequence.
* Sequence management: fixed an error occurring when generating sequence for some models.
* Update Axelor Message to 3.3.1 and Axelor Utils to 3.5.1.
* Partner: fixed the company department field to be editable.

#### Account

* Move template: fixed missing analytic axis when generating moves.
* Invoice/InvoiceTerm : added an automatic PFP validator synchronization between invoice and invoice terms.
* Move: fixed VAT system not computed when account is set from partner defaults.
* InvoiceLine/MoveLine/Analytic: fixed wrong analytic axis requirement.
* Bank reconciliation: fixed empty analytic axis values on generated move lines.
* Payment Session: fixed offset increment in bill of exchange validation to only count processed invoice terms
* MassReconcile/MoveLine : added an info message when errors were encountered during process
* ACCOUNTINGBATCH / ANALYTICREVIEW : Ensure original sign is preserved when copying negative values.
* AccountingCutOff: fix inverted debit/credit move lines for deferred incomes cut-off.
* Payment Session: fixed detached entity error during bill of exchange validation with multiple invoice terms
* Move line consolidation: fixed an issue where the process could hang indefinitely when consolidating move lines with analytic distributions of the same size but different values.
* Fiscal Year: fixed closure of an fiscal year, when we have multiples companies
* Move line tax: fixed VAT system selection when creating tax move lines

#### Bank Payment

* BankOrderFile/CFONB: fixed the length of the ustrd to 140 to match CFONB norm.

#### CRM

* Event: fixed display of linked events in objects based on 'Related to' field.
* Partner: removed unused partner form view.

#### Production

* MRP line: fixed the issue where maturity date is not computed at the start of operations.
* Manuf order: fixed quantity conversion when BOM line unit differs from product unit.
* Manuf order: fixed many errors on manuf orders.
* Manuf order: fixed estimated date for in/out stock moves on change of planned dates.

#### Purchase

* Purchase Order Line: Fixed missing Delivery panel for service in PO lines.

#### Quality

* Quality control: fixed birt report parameters to use generic timezone and local instead of project.

#### Sale

* Sale order: updating the delivery address also updates the address in sale order lines.
* Sale order line: fixed the level indicator on change of sale order lines order by drag & drop.

#### Stock

* Inventory: block stock moves when an inventory is in progress on a parent location.
* Stock: fixed product tunnel code renaming issue on stock move printings.

#### Supply Chain

* Sale order: fixed the update of sale order line's delivery address on change of delivered partner.
* Stock move line: fixed the real quantity value when 'autoFillDeliveryRealQty' or 'autoFillReceiptRealQty' is disabled in the Supplychain app.
* Sale order: fixed an issue with sale order editable grid.

#### Talent

* Events: fixed errors when creating events without a job application.
* Job application: fixed the Show all events button.

#### Intervention

* Intervention: error on non conforming tag.


### Developer

#### Account

- Added AnalyticLineService in the MoveTemplateServiceImpl constructor

---

- Added AnalyticLineService in the BankReconciliationMoveGenerationServiceImpl constructor

---

- Changed the MoveLineService.reconcileMoveLinesWithCacheManagement to return the number of errors encountered.
- Changed the PaymentService.useExcessPaymentOnMoveLinesDontThrow to return the number of errors encountered.

---

Refactored MoveLineConsolidateServiceImpl.findConsolidateMoveLine() method:
- Removed unnecessary while loop that could cause infinite iteration
- Added proper return statement when analytic move lines have same size but different values
- Simplified null checks for analytic move line lists

#### Purchase

Replaced the attrs action `action-purchase-order-line-attrs-delivery-panel` with the method action `action-purchase-order-line-method-manage-delivery-panel-visibility`.

#### Stock

- Added StockLocationService in the StockMoveServiceImpl constructor

#### Supply Chain

- Added SaleOrderDeliveryAddressService in the SaleOrderOnChangeServiceImpl constructor

## [8.5.9] (2026-01-08)

### Fixes
#### Base

* User: fixed concurrent modification error when creating a contact for another user.
* Sequence: fixed unit tests after sequence management refactoring.
* Partner: fixed wrong registration code and VAT Number on the Axelor demo data partner.
* Sequence: added reserved sequence management system to address deadlock issues.

#### Account

* Invoice: fixed the default company tax number.
* Invoice: fixed the printing file generation on invoice ventilation when auto generation is enabled in invoice app, independent of the printing template toAttach flag.
* Sale invoice details: fixed the date format on report.
* Fixed asset: fixed the wrong depreciation move amount on the disposal year.
* MoveLine/VatSystem: fixed wrong vat system computation on generate counterpart action.

#### Budget

* Sale/Purchase order: fixed the error when auto computing budget distribution.
* BudgetDistribution : fixed the automatic compute via budget key when using multiple axis.
* Budget : fixed amount paid not updated at invoice payment (move reconcile).

#### Contract

* Contract template: fixed the display of 'Grouped Invoicing' and taxes on change of product on contract lines.

#### CRM

* Dashboard: removed duplicated dashlet 'dashlet.created.leads.by.industry.sector'.
* Dashboard: fixed the status issue on charts 'chart.leads.by.team.by.status.bar' and 'chart.leads.by.saleman.by.status.bar'.
* Dashboard: fixed the country issue on 'chart.leads.by.country.bar' chart.

#### GDPR

* GDPR: fixed an error occurring when retrieving data.

#### Helpdesk

* Ticket: fixed the display of some fields.

#### Human Resource

* Expense : changed expense so that could not be editable once validated.
* Timesheet: fixed an issue with timesheet completion when public holiday events planning is not set on the employee.
* Timesheet: fixed the generation of timesheet lines from the expected planning.

#### Production

* Prod process : fixed 'Stock move realize order select' doesn't take into account production config.
* Bom tree: fixed the qty scale based on nbDecimalDigitForBomQty.
* Manufacturing order: include per-piece work center cost in cost sheets.

#### Stock

* Stock move : fixed invoiced quantity issue on stock move lines of a new stock move from reversion.
* Stock move: fixed tracking number on back order.
* Inventory: Corrected PDF printing of inventories
* Stock move: fixed total without tax not updated.

#### Supply Chain

* SaleOrder : fixed set analytic on sale order line when loading pack.


### Developer

#### Base

Following the sequence management refactoring (ticket 105427), unit tests in TestSequenceService
were failing because they relied on mocked SequenceComputationService.

Changes made:
- Removed TestSequenceService.java: tests were redundant as the same functionality
  is now tested in SequenceComputationServiceTest
- Updated SequenceComputationServiceTest.java: added missing test cases migrated from
  TestSequenceService (uppercase/lowercase letter sequences, null lettersType handling)
- Removed unused method isSequenceAlreadyExisting() from SequenceService.java

---

Added new entity ReservedSequence to track sequence reservations with three statuses:
PENDING (0), CONFIRMED (1), RELEASED (2).

New services added:
- SequenceIncrementExecutor: executes sequence increments in isolated transactions
- SequenceReservationService: manages sequence reservations with transaction synchronization
- SequenceComputationService: computes sequence numbers (pure logic, no DB access)
- ReservedSequenceCleanupService: cleans up orphaned reservations

New batch added: Reserved sequence cleanup

New configuration in AppBase:
- sequenceIncrementTimeout: timeout in seconds for sequence increment (default: 5)

This feature can require a new base batch and a scheduler. 
There are init datas on the ticket PR for it : https://github.com/axelor/axelor-open-suite/pull/15416/files
Please add this to your instance and use the scheduler every day by default.

Database migration required - see SQL script below.

```sql
-- Create new table BASE_RESERVED_SEQUENCE
create table if not exists base_reserved_sequence
(
id                  bigint    not null primary key,
archived            boolean,
import_id           varchar(255) unique,
import_origin       varchar(255),
process_instance_id varchar(255),
version             integer,
created_on          timestamp,
updated_on          timestamp,
attrs               jsonb,
caller_class        varchar(255),
caller_field        varchar(255),
generated_sequence  text      not null,
reserved_at         timestamp not null,
reserved_num        bigint    not null,
status              integer,
created_by          bigint references auth_user,
updated_by          bigint references auth_user,
sequence            bigint    not null references base_sequence,
sequence_version    bigint    not null references base_sequence_version
);

create index if not exists base_reserved_sequence_sequence_idx
on base_reserved_sequence (sequence);

create index if not exists base_reserved_sequence_sequence_version_idx
on base_reserved_sequence (sequence_version);

create index if not exists idx_reserved_seq_seq_version_status
on base_reserved_sequence (sequence, sequence_version, status);

create index if not exists idx_reserved_seq_status_reserved_at
on base_reserved_sequence (status, reserved_at);

-- Add new column to studio_app_base
alter table studio_app_base
add if not exists sequence_increment_timeout integer
constraint studio_app_base_sequence_increment_timeout_check
check ((sequence_increment_timeout >= 1) AND (sequence_increment_timeout <= 60));

-- Add new columns to base_batch
alter table base_base_batch
add if not exists orphan_reservation_timeout_minutes integer
constraint base_base_batch_orphan_reservation_timeout_minutes_check
check (orphan_reservation_timeout_minutes >= 1);
alter table base_base_batch
add if not exists confirmed_reservation_retention_days integer
constraint base_base_batch_confirmed_reservation_retention_days_check
check (confirmed_reservation_retention_days >= 1);
alter table base_base_batch
add if not exists delete_old_confirmed_reservations boolean;
```

#### Account

- Changed method signature from printAndSave(Invoice invoice, Integer reportType, PrintingTemplate invoicePrintTemplate, String locale) to printAndSave(Invoice invoice, Integer reportType, PrintingTemplate invoicePrintTemplate, String locale, boolean toAttach) in InvoicePrintService

#### Human Resource

- Added WeeklyPlanningService, LeaveRequestService and PublicHolidayHrService in TimesheetProjectPlanningTimeServiceImpl constructor

## [8.5.8] (2025-12-18)

### Fixes
#### Base

* Security; updated a dependency to avoid security issue.
* Data backup: added 'archived' field in backup.
* Sale: fixed global discounts error having line with price set to zero.
* Printing template: fixed titles on printing birt report for correct French translation.

#### Account

* Move line mass entry: fixed the value of VAT system on change of account.
* ACCOUNTING EXPORT: fixed balances in balance panel not updated during FEC export.
* Move line: fixed the value of tax lines and VAT system on move lines generated from invoices.
* Invoice: fixed missing siren label on invoice report.
* Move: fixed performance issues on move creation.
* Journal: empty the sequence field when changing company to avoid inconsistency.
* Invoice: fixed wrong auto-validation PFP from credit note.
* Fixed asset: fixed wrong full derogatory entry generated when disposing an asset.
* Move line: fixed the value of VAT system if empty on account.
* Accounting batch: fixed doubtful customer batch issue by not removing old invoice terms.
* Invoice/Consolidate: fixed the consolidate process when two moveline have different analytic
* InvoiceLine/MoveLine: fill the invoiceline information on the non deductible tax moveline.
* ACCOUNTING REPORT : Fixed an error when opening general balance in excel format

#### Budget

* Move/Budget : retrieve the invoiceline when creating budget on a moveline
* Global budget : fixed the view to display the budget if no budget level is created
* Budget : set company on budgets generated by budget template.

#### Cash Management

* Forecast recap line: fixed the missing bank details in case of sale/purchase order with time tables.

#### Human Resource

* Expense/BankOrder: fixed the wrong bank details used on multi currency expense
* Move line: fixed the value of tax lines and VAT system on move lines generated from expenses.
* Job application: fixed the 'Hire Candidate' button when the status is 'Hired'.
* Expense: fixed wrong hidden condition on refuse button.

#### Production

* Manuf order: fixed the calculation of the required quantity to produce for semi-finished products.
* Manufacturing order: fixed missing quantity in to consumed product list.
* Manuf order: fixed planned end date when generating a manufacturing order from a production order with 'At the latest' scheduling.
* Fix incorrect quantity on ManufOrder generated from SaleOrder
* Invoice: fixed an error occurring on bill of material import validation.
* MRP: manufacturing proposals now consider economic manuf. qty
* Product: fixed an error occurring when deleting a product variant.
* Stock move: fixed production cost price anomaly on outgoing products.

#### Quality

* QI Analysis: added check in XML import.

#### Sale

* Sale order: fixed the stock location on change of partner.
* Opportunity: generated quotations now correctly inherit the customer contact.
* Sale order: fixed an error occurring when confirming an order with splitting quotation and order enabled.
* Sale order: disabled the possibility to update the quantity of a start pack line.
* Sale order: added reverse charge process.

#### Stock

* Logistical form: fixed the domain filter on stock move to block realized stock moves when 'Realize stock moves upon parcel/pallet collection' is enabled.
* Stock history line: fixed the number of decimals in quantity and price fields.
* Stock : prohibited selection of product model in inventory, stock correction and stock details by product.
* Stock correction: stock move now uses product average price when stock location line is not present

#### Supply Chain

* StockMove: fixed issue where total was not computed on fill real qty button.
* Mrp forecast: fixed domain filter on stock location in order to be able to select the right storable product.
* Sale order: fixed shipment mode not filled when creating directly from partner form.
* Purchase order: fixed the value of 'Invoiced Amount (excl. tax)' in case of multi-order invoices.
* Invoice: fixed cut off dates when the interco invoice is generated.
* Stock details by product: fixed duplicated entries in projected stock chart.
* Mrp forecast: fixed domain filter on stock location in order to be able to select the right stock location.


### Developer

#### Base

Upgraded the tika-core dependency to 3.2.3 to fix an important security breach.

#### Account

- Added MoveLineRecordService in the MoveLineCreateServiceImpl constructor

---

- Script to remove action deleted from the sources :
DELETE FROM meta_action WHERE name IN ('action-move-partner-onselect','action-move-method-trading-name-onselect','action-move-method-company-onselect','action-move-line-method-account-onselect','action-move-line-method-partner-onselect');

---

Changed action record name 'action-journal-record-reset-valid-account-set' to 'action-journal-record-reset-values'

---

Introduce PfpService in InvoiceTermPfpUpdateService and ReconcileInvoiceTermComputationService constructors.

---

- Added the AccountManagementService in the MoveLineCreateServiceImpl constructor.

#### Production

- ManufOrderStockMoveServiceImpl constructor is updated to introduce StockMoveToolService

#### Sale

- Added TaxService in SaleOrderLineCreateTaxLineServiceImpl constructor
- Added AppBaseService in SaleOrderLineCreateTaxLineServiceImpl constructor  
- Added a new boolean as parameter in the SaleOrderLineCreateTaxLineServiceImpl.getOrCreateLine  
- Added a new boolean as parameter in the SaleOrderLineCreateTaxLineServiceImpl.createSaleOrderLineTax

-- migration script to add column reverse_charged in sale_order_line_tax table
ALTER TABLE sale_sale_order_line_tax ADD COLUMN IF NOT EXISTS reverse_charged boolean;

#### Supply Chain

-- migration script to update amount_invoiced in Purchase Order table
UPDATE purchase_purchase_order PurchaseOrder
SET amount_invoiced =
(
    CASE
      WHEN PurchaseOrder.currency <> Company.currency
       AND PurchaseOrder.company_ex_tax_total <> 0
      THEN PurchaseOrder.ex_tax_total *
          (
              (
                  COALESCE((
                      SELECT SUM(InvoiceLine.company_ex_tax_total)
                      FROM account_invoice_line InvoiceLine
                      JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
                      WHERE ((InvoiceLine.purchase_order_line IN (
                          SELECT id FROM purchase_purchase_order_line WHERE purchase_order = PurchaseOrder.id) AND Invoice.purchase_order IS NULL
                      ) OR Invoice.purchase_order = PurchaseOrder.id)
                      AND Invoice.operation_type_select = 1
                      AND Invoice.status_select = 3
                  ), 0)
                  -
                  COALESCE((
                      SELECT SUM(InvoiceLine.company_ex_tax_total)
                      FROM account_invoice_line InvoiceLine
                      JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
                      WHERE ((InvoiceLine.purchase_order_line IN (
                          SELECT id FROM purchase_purchase_order_line WHERE purchase_order = PurchaseOrder.id) AND Invoice.purchase_order IS NULL
                      ) OR Invoice.purchase_order = PurchaseOrder.id)
                      AND Invoice.operation_type_select = 2
                      AND Invoice.status_select = 3
                  ), 0)
              ) / PurchaseOrder.company_ex_tax_total
          )
      ELSE
          COALESCE((
              SELECT SUM(InvoiceLine.company_ex_tax_total)
              FROM account_invoice_line InvoiceLine
              JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
              WHERE ((InvoiceLine.purchase_order_line IN (
                  SELECT id FROM purchase_purchase_order_line WHERE purchase_order = PurchaseOrder.id) AND Invoice.purchase_order IS NULL
              ) OR Invoice.purchase_order = PurchaseOrder.id)
              AND Invoice.operation_type_select = 1
              AND Invoice.status_select = 3
          ), 0)
          -
          COALESCE((
              SELECT SUM(InvoiceLine.company_ex_tax_total)
              FROM account_invoice_line InvoiceLine
              JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
              WHERE ((InvoiceLine.purchase_order_line IN (
                  SELECT id FROM purchase_purchase_order_line WHERE purchase_order = PurchaseOrder.id) AND Invoice.purchase_order IS NULL
              ) OR Invoice.purchase_order = PurchaseOrder.id)
              AND Invoice.operation_type_select = 2
              AND Invoice.status_select = 3
          ), 0)
    END
)
FROM base_company Company
WHERE PurchaseOrder.company = Company.id;

## [8.5.7] (2025-12-04)

### Fixes
#### Base

* Sequence: fixed full name computation on save.
* App base: fixed the display of testing panel.
* Partner: alert the user when using the API Sirene and the key was emtpy in the configuration.
* Account management : fixed fr translation on taxes
* Base: fixed data init error when creating a new database.

#### Account

* Invoice: note panel still visible even if invoiceCommentsPanel is empty in BIRT.
* Analytic move line: fixed the percentage validation logic for analytic reverse lines.
* Reconcile group: prevent move line reconciliation across different companies.
* Invoice term: added a check to prevent reconciling a holdback invoice term before other invoice terms are paid during a payment session or manual reconciliation.
* Account: fixed the issue where the status button title was incorrect when opening an account from the partner form.
* Reconcile: added missing translation for Debit and Credit move line amount remaining.
* Invoice/PurchaseOrder/SaleOrder: fixed the rounding issue on tax generation.
* Invoice: fixed the check for financial discount accounts when no financial discount is selected.

#### Bank Payment

* Bank reconciliation : fixed moves ongoing reconciled line balance to uses only one company.

#### Cash Management

* Forecast recap: fixed an issue related to dates for purchase order.

#### Contract

* Contract batch: fixed grouped invoicing in case of supplier contracts.

#### Production

* Operation order: fixed missing stock location for consumed stock move lines.
* Bill of material line: fixed the value of bill of material on change of product.
* MRP: added an explicit error message instead of a NPE when bill of material is missing on manufacturing proposal.
* Bill of material: fixed an issue where tree view was not displayed properly.

#### Purchase

* Purchase request: fixed NPE on generating purchase order if company is empty.

#### Quality

* Sequence : fixed missing translation for Required document.

#### Sale

* Sale order line: fixed issue where duplicating a line did not include its sub lines.
* Sale order: fixed error when merging sale quotations with new versions.
* Sale order: fixed price list date validity check.
* Sale order: fixed ordered indicator when ordering all with quotation and order split.
* Sale order: fixed an error occurring when opening form view of a sale order line in confirmation wizard.
* Sale order: reverse the button to transform the quotation into order.

#### Stock

* Stock move line: fixed field type for 'counter' on tracking number wizard form.
* Conformity certificate: fixed stock move line qty in BIRT report.
* Stock move: fixed an issue where the 'Split into 2' feature did not work when splitting a line with a tracking number.
* Stock move: fixed the PFP buttons to display only for supplier moves.

#### Supply Chain

* MrpLineType: fixed helper translation.
* Invoice: fixed fiscal position when the interco invoice is generated.
* Sale order: fixed the value of 'Invoiced Amount (excl. tax)' in case of multi-order invoices.


### Developer

#### Purchase

- Changed the PurchaseRequestService.generatePo method to use a default company too.

#### Supply Chain

-- migration script to update amount_invoiced in Sale Order table

UPDATE sale_sale_order SaleOrder
SET amount_invoiced =
(
    CASE
      WHEN SaleOrder.currency <> Company.currency
       AND SaleOrder.company_ex_tax_total <> 0
      THEN SaleOrder.ex_tax_total *
          (
              (
                  COALESCE((
                      SELECT SUM(InvoiceLine.company_ex_tax_total)
                      FROM account_invoice_line InvoiceLine
                      JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
                      WHERE InvoiceLine.sale_order_line IN (
                          SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
                      )
                      AND Invoice.operation_type_select = 3
                      AND Invoice.status_select = 3
                  ), 0)
                  -
                  COALESCE((
                      SELECT SUM(InvoiceLine.company_ex_tax_total)
                      FROM account_invoice_line InvoiceLine
                      JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
                      WHERE InvoiceLine.sale_order_line IN (
                          SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
                      )
                      AND Invoice.operation_type_select = 4
                      AND Invoice.status_select = 3
                  ), 0)
              ) / SaleOrder.company_ex_tax_total
          )
      ELSE
          COALESCE((
              SELECT SUM(InvoiceLine.company_ex_tax_total)
              FROM account_invoice_line InvoiceLine
              JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
              WHERE InvoiceLine.sale_order_line IN (
                  SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
              )
              AND Invoice.operation_type_select = 3
              AND Invoice.status_select = 3
          ), 0)
          -
          COALESCE((
              SELECT SUM(InvoiceLine.company_ex_tax_total)
              FROM account_invoice_line InvoiceLine
              JOIN account_invoice Invoice ON Invoice.id = InvoiceLine.invoice
              WHERE InvoiceLine.sale_order_line IN (
                  SELECT id FROM sale_sale_order_line WHERE sale_order = SaleOrder.id
              )
              AND Invoice.operation_type_select = 4
              AND Invoice.status_select = 3
          ), 0)
    END
)
FROM base_company Company
WHERE SaleOrder.company = Company.id;

## [8.5.6] (2025-11-26)

### Fixes
#### Base

* Product: fixed a potential error due to missing product company when generating variant product.

#### Account

* Invoice line: fixed error when opening an invoice line from a sale order line.
* Reconcile : added an error when trying to pay a holdback invoice terms on an invoice with remaining ones

#### Bank Payment

* Bank order line: added a check for missing receiver bank details when registering an expense payment.
* PAYMENTSCHEDULE : The rejectReason field has been fixed so that it no longer accepts string values.

#### Budget

* Purchase order: fixed an error when displaying list of purchase order lines.

#### Contract

* Contract: fixed trading name on consumption invoice when trading name management is enable.

#### CRM

* Opportunity: display the partner popup when moving an opportunity to 'Closed won' in Kanban view.

#### Production

* ManufOrder: fixed NPE due to missing producible qty when computing the missing components label.

#### Project

* Project: fix activity dates format according to user's localization
* ProjectTask : Move Progress computation process from business project to project module.

#### Sale

* Sale order: hide already processed line when splitting quotation and sale order.

#### Stock

* Stock move: fixed the wrong quantity invoiced in the case of partial invoicing.

#### Supply Chain

* Stock move: fixed requested reserved qty for stock move returns.
* MRP: MRP result grid view is no longer editable.
* Sale order: fixed the domain for sale orders without stock move.


### Developer

#### Budget

A script need to be executed to remove an non necessary action view override. DELETE FROM meta_action WHERE xml_id='budget-purchase-order-see-purchase-order-lines';

#### Stock

- Changed method signature from isStockMoveInvoicingPartiallyActivated(Invoice,StockMoveLine) to isStockMoveInvoicingPartiallyActivated(Invoice) in WorkflowVentilationServiceSupplychainImpl

## [8.5.5] (2025-11-20)

### Fixes
#### Production

* SaleOrderLine: fixed the initialisation of quantity to produce.


### Developer

#### Production

- Added SaleOrderLineComputeQtyService in the SaleOrderLineInitValueService constructor
- Moved the SaleOrderLineInitValueServiceImpl protected method initQty into a new service SaleOrderLineComputeQtyService

## [8.5.4] (2025-11-20)

### Fixes
#### Base

* User: fixed permissions for 'demoerp' user.
* Quick menu: fixed the title for the instance info.
* Product: fixed product variant config by creating a new one when duplicating a Product.

#### Account

* Reconcile: fixed manual reconcile in the specific reconcile view.
* Invoice: fixed the division by zero error and NPE when registering a payment from an invoice with both a fiscal position and a financial discount set.
* Move: added origin in traceback while mass accounting during anomaly.
* Bank reconciliation: fixed the display of accounting moves line(s) to reconcile.
* Accounting report: fixed Aged balance and detailed customer balance report issue.
* Invoice term: fixed the scale of amount when computing the name.
* Payment session: fixed french translation for supplier and bank details in custom dashlet.
* Invoice: fixed attachment behavior when printing/regenerating to avoid duplicates and respect the attachment option, including on ventilation.
* MOVE : fixed inconsistant message when trying to delete a move
* Move line: fixed display condition and validity check on VAT System.

#### Budget

* Sale/Purchase order: fixed the performance issue due to the individual line update.

#### Contract

* Contract: fixed invoicing amounts not translated in french.

#### Human Resource

* Expense: fixed the currency for the advance amount field in form view.
* Expense API: fixed analytic move line not generated when creating expense line from API.
* Allocation line: fixed the value of project field on new.

#### Production

* SaleOrderLine: fixed the initialisation of quantity to produce.
* Product: fixed cost price and avg price when the product is manufactured for the first time.

#### Project

* Project: fixed sequence demo data.
* Project: added an error message when finishing a project if the default completed status was not configured.
* Project: fixed the performance issue in project form with many projects linked to a user.

#### Purchase

* Purchase order: fixed purchase order tax configuration when order were automatically generated.

#### Sale

* Sale order import: fixed an error occurring when importing lines with no tax lines.

#### Stock

* Stock correction: fixed the error message related to the tracking number check.
* Bill of material: fixed decimal digit number for bill of material line.
* Stock move: do not group stock move by status in grid view.
* Inventory: fixed an error occurring when there were more than 2 duplicated inventory lines.
* Partner: fixed the form view title for Freight Carrier.

#### Supply Chain

* Supplychain : fixed an issue where nothing happened when launching the invoicing batch.
* Sale order: fixed sale order invoicing state when invoiced amount is superior to the sale order total w.t.
* Invoice/PurchaseOrder : fixed the link between an advance payment and an invoice from the same purchase order


### Developer

#### Account

- Removed the checkReconcile method from ReconcileCheckService.
- Removed the isEnoughAmountToPay method from InvoiceTermToolService.

Script to remove a deleted action : 
- DELETE FROM meta_action WHERE name = 'action-reconcile-method-check-reconcile';

#### Production

- Changed the ManufOrderWorkflowServiceImpl.updateProductCostPrice parameters to add a BigDecimal costPrice

#### Purchase

Added PurchaseOrderTaxService to PurchaseOrderCreateServiceImpl constructor.

## [8.5.3] (2025-11-06)

### Fixes
#### Base

* Theme: fixed logo on default theme.
* Account Management: fixed duplicate company selection for product families
* Currency conversion: updated old API for currency conversion.
* Indicator: fixed display issue and demo data.
* Bank details: fixed some iban fields when adding bank details from partner view.

#### Account

* Invoice: keep advance payments empty on validate if user cleared them in draft.
* Invoice: correct due dates with multi‑term payment conditions when Free is enabled on payment conditions
* Reconcile: avoid negative amount when duplicating a reconcile.
* Invoice: fixed an issue where Payment mode on invoice term is changed after the ventiation
* Invoice: fixed shipping date in invoice report.
* FixedAsset: fixed lines amount's after split
* Move line query: fixed selected move lines unreconcilation.
* Account management: fixed typo when importing chart of accounts.
* Account: fixed the tax account setting on account charts demo/l10n.

#### Human Resource

* Expense: fixed currency initialization on the lines.

#### Project

* Project: fixed partner informations when generating a project from a sale order.
* Project: fixed project generation when the partner name contains an apostrophe.

#### Stock

* Stock move: fixed title for Customer deliveries invoice button.
* Stock move: fixed display of currency on the form view in the viewer of 'exTaxTotal'.

#### Supply Chain

* Sale order: fixed issue where duplicated lines were not visible in mass invoicing


### Developer

#### Base

Implemented domain filtering to prevent duplicate AccountManagement records for the same company and ProductFamily combination.

-- Add unique constraint to prevent future duplicates
ALTER TABLE account_account_management 
ADD CONSTRAINT uk_product_family_company_unique 
UNIQUE (product_family, company);

---

-- migration script to update bank_code, sort_code, account_nbr and bban_key in bank details table

UPDATE base_bank_details BankDetails
SET bank_code = SUBSTRING(BankDetails.iban FROM 5 FOR 5)
FROM base_bank Bank
WHERE BankDetails.bank = Bank.id
  AND Bank.bank_details_type_select = 1
  AND (BankDetails.bank_code IS NULL OR BankDetails.bank_code = '')
  AND BankDetails.iban IS NOT NULL;

UPDATE base_bank_details BankDetails
SET sort_code = SUBSTRING(BankDetails.iban FROM 10 FOR 5)
FROM base_bank Bank
WHERE BankDetails.bank = Bank.id
  AND Bank.bank_details_type_select = 1
  AND (BankDetails.sort_code IS NULL OR BankDetails.sort_code = '')
  AND BankDetails.iban IS NOT NULL;

UPDATE base_bank_details BankDetails
SET account_nbr = SUBSTRING(BankDetails.iban FROM 15 FOR 11)
FROM base_bank Bank
WHERE BankDetails.bank = Bank.id
  AND Bank.bank_details_type_select = 1
  AND (BankDetails.account_nbr IS NULL OR BankDetails.account_nbr = '')
  AND BankDetails.iban IS NOT NULL;

UPDATE base_bank_details BankDetails
SET bban_key = RIGHT(BankDetails.iban, 2)
FROM base_bank Bank
WHERE BankDetails.bank = Bank.id
  AND Bank.bank_details_type_select = 1
  AND (BankDetails.bban_key IS NULL OR BankDetails.bban_key = '')
  AND BankDetails.iban IS NOT NULL;

## [8.5.2] (2025-10-30)

### Fixes
#### Base

* Import history : the error file field is now hidden if empty and its title has been improved.

#### Account

* InvoiceTerm/PfpValidateStatus : fixed a technical error by changing the Listener.
* Invoice: fixed the invoice generation.

#### Bank Payment

* BankOrder : fixed the bank code on the cfonb160 format
* Bank reconciliation: improved global performance and UX.
* Bank reconciliation: fixed balances compute takes a lot of time to finish.

#### Supply Chain

* Purchase order: correclty clear the origin of a tracking number linked to purchase order when cancelling one.
* Fiscal position: added a consistency control on fiscal position for sale order, move and invoice.


### Developer

#### Account

Changed the checkOtherInvoiceTerms function from InvoiceTermPfpService to InvoiceTermPfpToolService.
Changed the checkOtherInvoiceTerms function from MoveInvoiceTermService to MovePfpToolService.

Added MovePfpToolService in MoveGroupServiceImpl constructor.
Added MovePfpToolService in MoveGroupBudgetServiceImpl constructor.
Added MovePfpToolService in MoveRecordUpdateServiceImpl constructor.

#### Bank Payment

- Removed 'action-bank-reconciliation-line-method-set-selected' action and setSelected() method from controller and service and replaced it with 'action-bank-reconciliation-line-record-set-selected' to select/unselect bank reconciliation lines.

---

- `getMoveLines(), computeMovesReconciledLineBalance() and computeMovesUnreconciledLineBalance()` methods from `BankReconciliationBalanceComputationServiceImpl` have been replaced by `computeBalances(Account)` method to compute moves reconciled/unreconciled balance.

## [8.5.1] (2025-10-23)

### Fixes
#### Base

* Unit conversion: optimized unit conversion retrieval with caching.
* Data backup: fixed field type for 'importId'.
* API SIREN : Fixed error encountered during the data retrieval process for a specific SIRET.
* GlobalAuditInterceptor : Fix null pointer exception on deleting records
* Data Backup: fixed the display of the field 'updateImportId'.
* API SIREN : Change the default sireneUrl.

#### Account

* Invoice/InvoiceTerm: Fixed the change of invoice term's due date after invoice's due date change on a free payment condition.
* Move line: correct number of currency decimal scale in move line grid.
* Accounting report: fixed Aged balance report to use invoice payments instead of invoice terms for accurate balance.
* Move group: Fixed incorrect assignment to pfpValidateStatusSelect.
* Invoice : fixed unpaid filter for advance payment invoices.
* INVOICE / DEBTRECOVERY : Invoice linked to a move having ignoreInDebtRecoveryOk as true are now ignored.
* Invoice: Convert cut off dates to real fields
* MOVE/MOVELINE:fixed advanced filter not displayed unless the whole page is refreshed
* PARTNER/PAYMENTCONDITION : Set accounting config default payment condition on partners.
* ACCOUNT : Correct display condition on vatSystemSelect and isTaxRequireOnMoveLine for tax type accounts.

#### Bank Payment

* BankOrder: fixed the technical error when the bank order is not created with all fields due to wrong import.

#### Business Project

* ProjectTask: add imputable field on project task

#### CRM

* Opportunity : set a default value for team and company and add filter for the team and the assignee user
* Opportunity form: added buttons on 'Sale quotations/orders' dashlet to create a new quotation

#### Human Resource

* Expense: fixed the currency in BIRT report.
* Expense Line: restrict displayed tasks to 'In progress' projects only.

#### Production

* Manuf Order: fixed issue where parent mo was not filled correctly on multi level planning.
* Production/Manuf order: fixed missing mappedBy in M2M relation between manuf order and production order.

#### Project

* Project: removed 'Enable task signature' from App project and 'Signature' from Project task.

#### Purchase

* Mrp: fixed notes to display on the purchase order are not automatically filled.

#### Sale

* Sale order : fixed end of pack line placement in sale order report.
* Sale order : fixed SubTotal cost price doesn't take into account the qty.
* Sale order line: automatically fill the user on delivery and production blocking.

#### Stock

* Stock move: fixed display issue in form view.
* Stock dashboard: deliveries dashboards are now filtered on virtual stock location.

#### Supply Chain

* PurchaseOrderLine : Invoiced must only be enabled if invoice generated InvoicingProject
* Sale order / Advance payment: fixed the advance payment amount at wizard opening.
* Order/AvancePayment: fixed the advance payment amount from sale/purchase order
* INVOICE : Set interco as true when generating invoice from an interco saleOrder / purchaseOrder.


### Developer

#### Base

UPDATE studio_app_base SET sirene_url = 'https://api.insee.fr/api-sirene/3.11';

#### Bank Payment

Added BankOrderCheckService in the BankOrderCreateService constructor. Added BankOrderCheckService in the BankOrderCreateServiceHr constructor. Changed the BankOrderCheckService.checkPreconditions(BankOrder bankOrder) in checkPreconditions(PaymentMode paymentMode, Integer partnerType, LocalDate bankOrderDate, Company senderCompany, BankDetails senderBankDetails)

#### Sale

- SaleOrderLineCostPriceComputeServiceImpl consturctor is updated to introduce SaleOrderLineProductService

#### Supply Chain

Removed CommonInvoiceService.createInvoiceLinesFromOrder Changed the parameter of PurchaseOrderInvoiceService.createInvoiceAndLines from (PurchaseOrder,List<PurchaseOrderLineTax>,Product,BigDecimal,int,Account) to (PurchaseOrder,Product,BigDecimal,int,Account) Changed the parameter of PurchaseOrderInvoiceService.createInvoiceLines from (Invoice,List<PurchaseOrderLineTax>,Product,BigDecimal) to (Invoice,List<PurchaseOrderLine>,Product,BigDecimal) Changed the parameter of InvoiceLineOrderService.getInvoiceLineGeneratorWithComputedTaxPrice from (Invoice,Product,BigDecimal,OrderLineTax,SaleOrderLine,PurchaseOrderLine) to (Invoice,Product,BigDecimal,SaleOrderLine,PurchaseOrderLine,BigDecimal,Set<TaxLine>) Changed the parameter of SaleOrderInvoiceService.createInvoiceAndLines from (SaleOrder,List<SaleOrderLineTax>,Product,BigDecimal,int,Account) to (SaleOrder,Product,BigDecimal,int,Account) Changed the parameter of SaleOrderInvoiceService.createInvoiceLines from (Invoice,List<SaleOrderLineTax>,Product,BigDecimal) to (Invoice,List<SaleOrderLine>,Product,BigDecimal)

## [8.5.0] (2025-10-17)

### Features
#### Base

* Updated Axelor Utils dependency to 3.5.
* Map: added an assistant to create map views.
* Partner: created a new API endpoint to create a partner.

#### CRM

* Opportunity: added a button to create a new quotation from opportunity form.

#### HR

* Expense: added multi-currency support.
* Leave request: created a new batch to generate leave requests.

#### Purchase

* Purchase order: added possibility to modify a validated order.

#### Sale

* Sale order: added shipping cost to sale order.
* Sale order: created a new API endpoint to define payment information on sale order creation.
* Sale order: created a new API endpoint to define partner information on sale order creation.

#### Account

* Invoice: added a new button to remove a payment from an invoice.
* Invoice: added a new button to cancel a payment from an invoice.
* FEC import: manage analytic move lines.
* FEC import: added a new button to visualize the imported lines.
* Account: added a new button to copy accounts to other companies.

#### Bank payment

* Bank statement: added CAMT.053 file support.

#### Stock

* Packaging: created a new API endpoint to manage packaging.
* Packaging: created a new API endpoint to manage packaging line.
* Packaging: created a new API endpoint to create a logistical form.
* Packaging: created a new API endpoint to manage logistical form.
* Product: added a default stock location configuration.
* Stock location: added consignment stock for subcontracting.
* Stock move: created a new API endpoint to update a stock move description.

#### Production

* Packaging: added packaging feature and improved logistical form.

#### Maintenance

* Maintenance: created a new API endpoint to create maintenance requests.

#### Production

* Production order: created a new batch to created production order.
* Operation order: created a new API endpoint to create and manage consumed product on operation order.

#### Project

* Project: added favourites projects and observer members.

#### Contract

* Contract: added a new button to create an intervention from a contract.
* Contract: created a new API endpoint to manage a to-do list.

#### Quality

* Product: added a new product characteristics feature.
* Tracking number: added a new product characteristics feature.
* Partner: added a new quality tab in form.
* Product: added a new quality tab in form.
* Quality: improved quality audit.
* Quality: added required documents feature.
* Quality improvement: created a new API endpoint to manage attached files.

#### Mobile Settings

* Maintenance: added new configuration to manage maintenance requests.
* QI detection: added new configuration to set a default value for QI detection.

### Changes

#### Base

* Added colors for selections.
* Added check messages on init and demo data.
* Data backup: added a reference date to be taken into account.
* Data backup: added a new import origin column.
* Data backup: sorted imported file column.
* Translation: added a tracking workflow with history.
* Product: moved unit fields to the correct panels.
* Data import: technical improvement of CSV data import.
* Avanced export: added an option to select the title of the column to export.

#### HR

* Employee: added storage of the daily salary cost in employee form.
* Job application: improved the view and added new fields.
* Extra hours: removed max limitation on increase field.

#### Purchase

* Call for tenders: added generation of a sale order from offers.
* Call for tenders: added a new default sequence.
* Call for tenders: added generation of call for tenders from MRP.
* Partner price list: added possibility to directly select purchase partner from the form.

#### Sale

* Partner price list: added possibility to directly select sale partner from the form.

#### Account

* Reconcile: added new fields on grid view.
* Accounting report: updated the title of the field 'Display only not completely lettered move lines' for 'Exclude totally reconciled moves'.
* Journal: updated demo data.
* Fixed asset: managed different customer on fixed asset disposal.


#### Bank payment

* Bank statement query: added translatable property to the name field.

#### Stock

* Stock move: grouped grid views by status.

#### Supplychain

* Sale order line: added estimated shipping date.
* Purchase order line: added estimated receipt date.
* Purchase order: automatically compute 'interco' field on purchase order generation.

#### Project

* Project planning time: grouped grid view by employee field.
* Timesheet line: grouped grid view by employee field.

#### Contract

* Contract: grouped grid view by status field.

#### Business project

* Removed business project from community edition.

### Fixes

#### Base

* Moved print email method to axelor-message.
* Sale order/partner: fixed translations.
* App base: fixed translation of product sequence type.
* Init/demo data: fixed some init and demo data.

#### Sale

* Invoice: fixed an issue where an invoice ventilation could throw an exception.

#### Account

* Preparatory process: fixed an issue with multi tax.

#### Stock

* Mass stock move: improved display and process.

#### Supplychain

* Sale order: fixed the display of stock move linked to a sale order.

#### Production

* Bill of material: added default value for calculation quantity.
* Manuf order: fixed relation with production order.

[8.5.38]: https://github.com/axelor/axelor-open-suite/compare/v8.5.37...v8.5.38
[8.5.37]: https://github.com/axelor/axelor-open-suite/compare/v8.5.36...v8.5.37
[8.5.36]: https://github.com/axelor/axelor-open-suite/compare/v8.5.35...v8.5.36
[8.5.35]: https://github.com/axelor/axelor-open-suite/compare/v8.5.34...v8.5.35
[8.5.34]: https://github.com/axelor/axelor-open-suite/compare/v8.5.33...v8.5.34
[8.5.33]: https://github.com/axelor/axelor-open-suite/compare/v8.5.32...v8.5.33
[8.5.32]: https://github.com/axelor/axelor-open-suite/compare/v8.5.31...v8.5.32
[8.5.31]: https://github.com/axelor/axelor-open-suite/compare/v8.5.30...v8.5.31
[8.5.30]: https://github.com/axelor/axelor-open-suite/compare/v8.5.29...v8.5.30
[8.5.29]: https://github.com/axelor/axelor-open-suite/compare/v8.5.28...v8.5.29
[8.5.28]: https://github.com/axelor/axelor-open-suite/compare/v8.5.27...v8.5.28
[8.5.27]: https://github.com/axelor/axelor-open-suite/compare/v8.5.26...v8.5.27
[8.5.26]: https://github.com/axelor/axelor-open-suite/compare/v8.5.25...v8.5.26
[8.5.25]: https://github.com/axelor/axelor-open-suite/compare/v8.5.24...v8.5.25
[8.5.24]: https://github.com/axelor/axelor-open-suite/compare/v8.5.23...v8.5.24
[8.5.23]: https://github.com/axelor/axelor-open-suite/compare/v8.5.22...v8.5.23
[8.5.22]: https://github.com/axelor/axelor-open-suite/compare/v8.5.21...v8.5.22
[8.5.21]: https://github.com/axelor/axelor-open-suite/compare/v8.5.20...v8.5.21
[8.5.20]: https://github.com/axelor/axelor-open-suite/compare/v8.5.19...v8.5.20
[8.5.19]: https://github.com/axelor/axelor-open-suite/compare/v8.5.18...v8.5.19
[8.5.18]: https://github.com/axelor/axelor-open-suite/compare/v8.5.17...v8.5.18
[8.5.17]: https://github.com/axelor/axelor-open-suite/compare/v8.5.16...v8.5.17
[8.5.16]: https://github.com/axelor/axelor-open-suite/compare/v8.5.15...v8.5.16
[8.5.15]: https://github.com/axelor/axelor-open-suite/compare/v8.5.14...v8.5.15
[8.5.14]: https://github.com/axelor/axelor-open-suite/compare/v8.5.13...v8.5.14
[8.5.13]: https://github.com/axelor/axelor-open-suite/compare/v8.5.12...v8.5.13
[8.5.12]: https://github.com/axelor/axelor-open-suite/compare/v8.5.11...v8.5.12
[8.5.11]: https://github.com/axelor/axelor-open-suite/compare/v8.5.10...v8.5.11
[8.5.10]: https://github.com/axelor/axelor-open-suite/compare/v8.5.9...v8.5.10
[8.5.9]: https://github.com/axelor/axelor-open-suite/compare/v8.5.8...v8.5.9
[8.5.8]: https://github.com/axelor/axelor-open-suite/compare/v8.5.7...v8.5.8
[8.5.7]: https://github.com/axelor/axelor-open-suite/compare/v8.5.6...v8.5.7
[8.5.6]: https://github.com/axelor/axelor-open-suite/compare/v8.5.5...v8.5.6
[8.5.5]: https://github.com/axelor/axelor-open-suite/compare/v8.5.4...v8.5.5
[8.5.4]: https://github.com/axelor/axelor-open-suite/compare/v8.5.3...v8.5.4
[8.5.3]: https://github.com/axelor/axelor-open-suite/compare/v8.5.2...v8.5.3
[8.5.2]: https://github.com/axelor/axelor-open-suite/compare/v8.5.1...v8.5.2
[8.5.1]: https://github.com/axelor/axelor-open-suite/compare/v8.5.0...v8.5.1
[8.5.0]: https://github.com/axelor/axelor-open-suite/compare/v8.4.8...v8.5.0
