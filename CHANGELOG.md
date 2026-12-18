## [9.1.16] (2026-12-18)

### Fixes
#### Base

* Upgrade to AOP 8.2.8
* Unit conversion: fixed new, changed or deleted unit conversions being ignored for up to 10 minutes.
* Team: fixed the follow and the team menu entry not removed when the last member or a follower is removed from the team form.
* Address: fixed address field titles shown in English for a French user on a database without demo data.
* User import: kept already hashed passwords instead of hashing them again.
* Dashboard: fixed an error when opening the recent contacts and recently created partners dashlets.
* Currency conversion: fixed the ECB rate update stopping for every currency when one currency could not be retrieved.
* Sequence: fixed script prefix and suffix options missing on expense and fixed asset sequences, and refused on sequences with a yearly or monthly reset.

#### Account

* Analytic accounting: fixed the analytic structure and the related accounts trees showing analytic accounts instead of analytic axes.
* Invoice: fixed a technical printing error shown instead of the missing printing settings message when ventilating or printing a ventilated invoice.
* Payment session: fixed an error when opening the payment sessions dashlet.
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
* Contract: fixed the invoice line description showing "null" and a period ending before it starts when the contract line has no description or starts after the invoiced period.
* Contract: fixed the lines of several contracts being mixed and the pack totals being wrong on a grouped or merged invoice.

#### Human Resource

* Employee: fixed 'New employees' and 'Active employees' filters showing no employee.
* Expense: fixed the analytic distribution of kilometric lines staying at zero.

#### Production

* Sale order: fixed missing semi-finished sub lines and an incomplete personalized bill of materials when selecting a manufactured product, and prevented a product from having both a commercial BOM and a production bill of materials.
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
* Declaration of exchanges: fixed the CSV export that failed with a Hibernate error.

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

Invoice lines generated from a contract no longer take the sequence of the contract line, they are numbered in generation order.
`InvoiceServiceImpl#getInvoiceLinesFromInvoiceList`, used by every invoice merge, now numbers the lines of all the merged invoices with a single counter, keeping the order of each invoice.

#### Human Resource

Added `ExpenseAnalyticService` as a constructor parameter of `KilometricExpenseServiceImpl`.

The kilometric fields of `expense-line-kilometric-grid` and `expense-line-kilometric-form` now call
`action-kilometric-allowance-group-compute` and `action-kilometric-allowance-group-compute-distance`.

#### Production

- Added `computeLineAndSubLinesFromProduct(SaleOrder, SaleOrderLine)` to `SaleOrderLineCommercialBomService`.
- Added `checkNoCommercialBom(Product)` and `checkCommercialAndDefaultBom(Product)` to `BillOfMaterialCheckService`.
- Added `BillOfMaterialCheckService` as a constructor parameter of `SaleOrderLineProductProductionServiceImpl`.
- The `onSave` of `product-form` is now `action-product-group-production-onsave` (production), which calls
  `action-product-method-check-commercial-and-default-bom` and then `action-group-product-onsave`.
- The `onChange` of `productCompanyListPanel` in `product-form` is now
  `action-product-group-production-product-company-list-onchange` (production), which calls
  `action-product-method-check-commercial-and-default-bom` and then `save`.

---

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

## [9.1.15] (2026-12-10)

### Fixes
#### Base

* Company: fixed bank details with an invalid IBAN being saved from the company form.
* Product: fixed company-specific values (average price, last purchase price, ...) not being kept up to date while product companies are not shown.
* Security: upgraded Apache Tika to fix the XXE vulnerability CVE-2025-66516.
* Bank details: fixed the IBAN field being editable when no bank is selected.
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

---

`libs.tika` (`org.apache.tika:tika-core`) is upgraded from 2.6.0 to 3.3.2 in `libs.gradle`
to fix CVE-2025-66516 (XXE). Custom modules relying on `libs.tika` or on Tika 2.x APIs
must be checked for compatibility with Tika 3.x.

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
- Added `CompanyRepository` as a constructor parameter of `ProductServiceImpl`,
  `ProductServicePurchaseImpl` and `ProductSupplychainServiceImpl`.
- Added `checkPurchasable(SaleOrderLine, Company)` to `SaleOrderPurchaseService`.
- Added `ProductCompanyService` as a constructor parameter of `SaleOrderPurchaseServiceImpl`.
- Added `checkPurchasableSaleSupply(SaleOrder)` to `SaleOrderLineCheckSupplychainService`.
- Added `ProductCompanyService` as a constructor parameter of `SaleOrderLineCheckSupplychainServiceImpl`.
- Added the action `action-product-method-check-purchasable-sale-supply` to the action group
  `action-group-product-onsave`.

## [9.1.14] (2026-12-04)

### Fixes
#### Base

* Unit conversion: fixed conversions failing, and stock quantities staying empty on products, when the application cache uses Redisson.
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

* Manufacturing order: fixed the error displayed instead of the start message when starting the order or one of its operations writes many records.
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
`745` instead of `741`. On a database that already ran the 9.1.12 script, run:

```sql
UPDATE base_birt_template_parameter p SET import_id = '745'
FROM base_birt_template t
WHERE t.id = p.birt_template AND t.import_id = '123' AND p.name = 'IncludeOutOfStock';

INSERT INTO base_birt_template_parameter (id, version, name, type, value, birt_template, import_id)
SELECT nextval('base_birt_template_parameter_seq'), 0, 'IncludeOutOfStock', 'boolean',
       '${hasVariable(''IncludeOutOfStock'')?IncludeOutOfStock:stockLocation?.includeOutOfStock}',
       t.id, CASE t.import_id WHEN '27' THEN '740' ELSE '745' END
FROM base_birt_template t
WHERE t.import_id IN ('27', '123')
  AND NOT EXISTS (SELECT 1 FROM base_birt_template_parameter p
                  WHERE p.birt_template = t.id AND p.name = 'IncludeOutOfStock');
```

## [9.1.13] (2026-11-27)

### Fixes
#### Base

* Upgrade to AOP 8.2.7
* PDF signature: fixed a memory leak after a hot redeployment of the application when PDF files were digitally signed.
* Sale order/Purchase order: fixed the server error when selecting the tax number, and similar errors on project, product, invoice and other forms.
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

* Maintenance order: fixed maintenance order hours being added to the machine operating duration.
* Equipment maintenance: fixed the cycle-based maintenance period being editable although the preventive maintenance batch does not use it.
* Preventive maintenance: the next maintenance date and the operating hours reference of the equipment are now updated when the request is completed, not when the batch creates it.

#### Purchase

* Purchase order line: fixed the A.T.I. unit price doubled when a non-deductible tax is set with the VAT, also on the generated invoices, receptions and invoice lines.

#### Stock

* Stock move, purchase request, timesheet: the status can no longer be changed through the generic REST API, only through the record actions. A realized stock move can no longer be realized a second time.
* Stock location: fixed the empty total sale value in the location financial data printing.
* Freight carrier mode: the French label is now 'Prestation de transport' instead of 'Mode de transporteur'.
* Stock move: the API internal move creation now checks the read access on the stock locations and the write access on the created move before realizing it, and fills the trading name from the source stock location.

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

---

`StockMoveService.createStockMoveMobility(StockLocation, StockLocation, Company, List)` no longer realizes
the stock move: it returns the planned move. The realization is done by
`StockMoveRestController.createInternalStockMove` after checking the write access on the created move.

Implementations calling this method and expecting a realized move must call
`StockMoveService.realize(StockMove)` themselves.

#### Supplier Management

-- Script
ALTER TABLE suppliermanagement_purchase_order_supplier_line ALTER COLUMN price TYPE numeric(20,10);

#### Supply Chain

Added `AppSupplychainService` as a constructor parameter of `StockMoveMultiInvoiceServiceImpl`.

---

- Added `checkInvoiceLineQuantities(Invoice)` to `SaleOrderInvoiceService`.
- Added `updateSaleOrderStockMoveInvoicing(SaleOrder)` to `StockMoveInvoiceService`.
- Added `computeCumulativeQty(SaleOrderLine)` to `SaleOrderLineSublineService`.
- Added `UnitConversionService`, `InvoiceLineRepository` and `SaleOrderLineSublineService` as constructor
  parameters of `SaleOrderInvoiceServiceImpl`, `SaleOrderInvoiceContractServiceImpl` and
  `SaleOrderBudgetServiceImpl`.
- Added `SaleOrderLineSublineService` as a constructor parameter of `StockMoveInvoiceServiceImpl` and
  `StockMoveInvoiceBudgetServiceImpl`.
- Added `SaleOrderInvoiceService` as a constructor parameter of `StockMoveMultiInvoiceServiceImpl`.
- Removed `allocateInvoiceLines` and `allocateUnlinkedInvoiceLines` from `StockMoveInvoiceServiceImpl`.
- Removed the action `action-app-supplychain-validate-invoice-generation`.

```sql
DELETE FROM meta_action WHERE name = 'action-app-supplychain-validate-invoice-generation';
```

## [9.1.12] (2026-11-13)

### Fixes
#### Base

* Upgrade to AOP 8.2.6
* User: fixed the save failing on a raw SQL error when the email of the partner is already used by another user.
* Email: fixed the `extend target not found` error on `$statusSelectTag` when loading the email form, by removing the status tag extension that duplicated the one of the message module.
* Partner: fixed the error displayed when opening the indicators from a customer form.
* ABC analysis: fixed cumulated percentages not reaching exactly 100 % on the last line, which could leave the last product without a class.
* Product: the shipping costs product checkbox is now available on service products, a shipping costs product created from the sales configuration is a sellable service by default, and shipping cost lines are no longer included in deliveries and receptions whatever the product type.
* Partner: fixed the duplicate registration number check skipped when editing a partner and missing numbers written with dots, slashes or dashes.
* MAP : Fix the Suppliers, Customers and Prospects maps being very slow with thousands of geolocated partners.
* Global tracking: fixed errors in processes reusing their records after saving 20 records or more at once.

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
* Call for tender: fixed duplication copying the offers and the offer import history.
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

## [9.1.11] (2026-10-30)

### Fixes
#### Base

* Demo data: added the Services product family to the advance payment invoice product so that advance payment invoices can be generated.
* Update axelor-utils to 4.0.3.
* User: adding or removing a team from the user form now updates the team subscription and the team menu entry.

#### Account

* Account configuration: fixed the error 'No such property: size' preventing to save the accounting configuration of a company managing analytic accounting.
* Accounting batch: fixed the cut-off leaving a partial unbalanced move when the prepaid expenses or deferred incomes account is not configured.
* Accounting batch: fixed the 'Accounting cut-off' batch for prepaid expenses and deferred incomes adding the amount of a move line booked on the opposite side (such as a discount line or a credit note line) instead of deducting it.
* Accounting report: fixed the aged balance missing supplier invoices and computing wrong amounts for credit notes, foreign currency invoices and invoices with several terms.
* Invoice: fixed the amount due in company currency that stayed unchanged on a paid foreign-currency advance payment invoice.
* Reconcile: fixed the foreign exchange gap move not being reversed when unreconciling a manual reconcile between foreign currency moves without invoice.
* Fixed asset: fixed accounting moves generated from derogatory lines not linked to the realize fixed asset lines batch.
* PFP delegation: fixed the French translations of the messages displayed when delegating the PFP validator.
* Accounting batch: fixed the analytic amounts on moves generated by the 'Accounting cut-off' batch from a move in foreign currency, they are now computed on the amount in company currency.
* Purchase/Sale order line: active analytic accounts without company are now proposed in the analytic distribution lines.
* Invoice: fixed delivery address displaying the billing address on read-only invoices.
* Invoice: fixed foreign exchange difference overstated by 0.01 when an invoice in currency with several invoice terms is paid term by term.
* Demo data: the bill of exchange cashing payment mode now has its accounting configuration (journal and cash account) for the company Axelor.
* Invoice: fixed the advance payments tab not displayed on a ventilated invoice with imputed advance payments.
* Invoice: fixed the reconciliation of an invoice in currency with a payment in company currency, blocked in case of foreign exchange loss and leaving an inconsistent amount due.
* Accounting export: fixed journal selection not being restricted to active journals of the export company.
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
* Contract: fixed missing cut-off dates on invoice lines generated from consumption and additional benefit lines.

#### Fleet

* Fleet: Fix the French translation of the odometer creation button and tab.
* Fleet: Remove an unused vehicle image action.
* Fleet: fixed an error when creating a new vehicle due to a missing form initialization action.
* Fleet: Fix kilometre selection in mileage records for all languages.
* Fleet: Remove the invalid unit column from the vehicle list.

#### Helpdesk

* Ticket: fixed SLA policies defined with a priority only (no team and no ticket type) never being applied to tickets, and the number of late tickets always displayed as 0 on the client portal.

#### Human Resource

* Timesheet line: fixed time logged from a project or a task being proposed on the timesheet of the project's assigned user instead of the connected user.

#### Maintenance

* Maintenance order: fixed the print button on each line of the maintenance order list having no effect.

#### Production

* Sale order: fixed slow confirmation when automatic production order generation is disabled.
* Sale order: fixed an error when confirming an order with several lines to produce while automatic planning of generated manufacturing orders is enabled.

#### Purchase

* Purchase order line: fixed the replace type price list price not applied to the unit price when the discount is included in the unit price.

#### Quality

* Quality improvement: fixed the decision distribution generated file missing its extension and ignoring the printing template file name script.

#### Sale

* Opportunity: the quotation generated from an opportunity now gets the default comments of the customer, as a quotation created directly.
* Sale order: fixed removing the global discount not resetting the discounts on sale order lines.
* Sale order: the discount columns of the line grid can now be hidden by a view extension or a grid customization.

#### Stock

* Stock move: fixed negative stock error on non stock managed products with a tracking number.
* Stock location line: skip lines with invalid product during import.
* Stock move: disabling the filter on available products is now taken into account on the lines already added.

#### Supply Chain

* Stock move line: fixed unit price conversion error when the unit conversion uses a formula.
* Sale order line: fixed the form being marked as modified as soon as it is opened.
* Purchase: Prevent duplicate supplier invoicing between purchase orders and receipts.
* Interco: fixed the tax on quotation and purchase order lines generated from an intercompany order, which copied the tax of the source order instead of the sale or purchase tax of the company.
* Sale order: fixed the shipping cost line whose unit price was reset to the product price whenever the order lines changed, leaving the line inconsistent. The price is now kept, unless pricing scales are enabled with a freight carrier mode, in which case the line is fully recomputed and the user is notified.
* Views: removed the duplicate definitions of the action 'action-prod-process-method-compute-hazard-phrases' and the view 'invoice-line-form', so that the sub invoice lines panel is displayed on the invoice line form.
* Stock move: fixed purchase receipts not realized during demo data import.
* Sale order: the shipping cost is now deducted from the gross margin, and the margin rate and markup are recomputed accordingly.
* Accounting batch: fixed customer and supplier returns being selected by the forecasted supplier/customer invoices cut-off batches.
* Sale order / Purchase order: fixed analytic distribution amounts staying at zero when selecting a product with a default analytic distribution template.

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

#### Production

SaleOrderConfirmProductionServiceImpl: the ProductionOrderSaleOrderService constructor parameter is now a Provider<ProductionOrderSaleOrderService>.
ProductionOrderSaleOrderMOGenerationServiceImpl: removed the unused ManufOrderService constructor parameter.

#### Sale

Added SaleOrderLineComputeService as parameter in SaleOrderGlobalDiscountServiceImpl's constructor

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

---

The view 'invoice-line-form' of the supplychain module is now an extension with the id
'supplychain-invoice-line-form', and the duplicate declaration of the action
'action-prod-process-method-compute-hazard-phrases' is removed. The following script removes the
records that may have been stored for these duplicates. Restart the application or restore all
views afterwards so that the invoice line form is computed again.

```sql
DELETE FROM meta_view
WHERE name = 'invoice-line-form'
  AND module = 'axelor-supplychain'
  AND xml_id IS NULL;

DELETE FROM meta_action duplicate
USING meta_action original
WHERE duplicate.name = 'action-prod-process-method-compute-hazard-phrases'
  AND original.name = duplicate.name
  AND original.id < duplicate.id;
```

---

Added updateAnalyticMoveLineAmounts(AnalyticLineModel) to AnalyticLineModelService.
PurchaseOrderLineServiceSupplyChainImpl.compute(PurchaseOrderLine, PurchaseOrder) and SaleOrderLineComputeSupplychainServiceImpl.computeValues(SaleOrder, SaleOrderLine) now call it after computing the totals.

#### Talent

AppraisalService:
- send(Appraisal): now throws AxelorException when no message template is configured for appraisals; the appraisal is only set to sent when the email is actually sent.
- createAppraisals(Appraisal, Set<Employee>, Boolean): now throws AxelorException.

## [9.1.10] (2026-10-16)

### Fixes
#### Base

* Upgrade to AOP 8.2.5
* Weekly planning: fixed the impossibility to recreate a deleted day and prevented saving a planning with the same day twice.
* Report: fixed BIRT prints failing with "Connection is closed" when the report loads an image such as the company logo.
* Product: fixed prices entered on the product form being ignored when product companies are not shown.
* Print template: the XML export works again. It no longer uses a class forbidden by the script policy, and the export and its import binding no longer reference the fields removed from the model (language, print settings, printing template format and link). The sub-templates are also exported with their own values instead of those of the parent template.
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
* Sale: fixed performance regression where computeValues was called for every SaleOrderLine outside the multi-line display guard.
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

#### Base

Use AppBaseService.getEnabledCompanySpecificProductFields() instead of getAppBase().getCompanySpecificProductFieldsSet().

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

## [9.1.9] (2026-10-01)

### Fixes
#### Base

* Job: fixed scheduled jobs running on the default tenant instead of their own tenant in multi-tenant mode.
* Schedules: add help explaining the Quartz cron syntax.
* Base: fixed the user preferences screen hiding the change password, two-factor authentication, API keys and device blocks.
* File: added the missing French translation of the record date field.
* Sequence: fixed duplicate key error when planning a manufacturing order and a released sequence reservation held a number already committed to another entity.

#### Account

* Invoice: fixed removing the global discount not resetting the discounts on invoice lines.
* Invoice: fixed missing foreign exchange gap and wrong amount due when an invoice in currency is settled by a move in company currency.
* Invoice: fixed foreign exchange difference understated by 0.01 leaving a reconcile difference on a fully paid invoice in currency.
* Account: fixed account full name not refreshed on company code change and saving an account outside an HTTP request.
* Analytic review: fixed the analytic move lines dashlet not being refreshed after a reverse, which allowed the same lines to be reversed several times.
* Accounting batch: fixed the cut-off batch failing on a move carrying an analytic revision, the generated cut-off move now keeps the revised analytic distribution.
* Partner: fixed tracking of the out payment condition field, which was not historized on update.
* Invoice term: fixed an error preventing PFP validation when invoice generation from stock moves is enabled.
* PFP: fixed the invoice PFP status not being refreshed and the balance invoice term not being created after a partial invoice term validation.
* Move: fixed a crash on validation when a move line account has no account type.
* Invoice payment: fixed unbalanced payment move when paying an invoice with a financial discount after changing the payment date, the amount or the discount option.
* Invoicing: fixed the ambiguous French translation of the invoice terms and payment schedules menus.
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
* Project: fixed the active project and favourite projects fields missing from the user preferences screen.

#### Sale

* Sale order: fixed 'Edit order' button not switching the form into edit mode when the order is opened in read mode.

#### Supply Chain

* Product stock details: fixed the status column on manufacturing order lists, which always showed the stock move status.
* Stock details by product: fixed error when clicking on 'See projected stock' button.
* Logistical form: fixed stock moves not all realized when the form is collected.


### Developer

#### Base

user-preferences-form is now an extension of the platform view instead of a full
redefinition. Platform fields (image, email, language, theme, singleTab, noHelp) are
reused, so userPreferencesPanel holds only AOS-specific fields. Extensions anchoring on
userPreferencesPanel/field[@name='image'] must be re-anchored.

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

## [9.1.8] (2026-09-17)

### Fixes
#### Base

* Base: fixed comparisons between a reference field and an id in domains and queries that were rejected since the migration to Hibernate 6.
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
* Bank reconciliation: fixed error when selecting an account on a reconciliation line.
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
* Production: fixed error on first save of a bill of materials with a production process and no component line.
* Production: sub manufacturing orders are now sized from the parent manufacturing order quantity to produce.
* Production: fixed stock moves generated for residual products when partially finishing a manufacturing order, and removed residual products from the products to produce list.

#### Project

* Project: fixed the French error message shown when the company has no project sequence.
* Project: copying a project now also copies its tasks, keeping the parent task hierarchy.
* Project: removed frequently updated records from the cache.

#### Purchase

* Purchase order line: fixed unit price being recomputed and overwritten when the line form is loaded.
* Purchase: removed frequently updated records from the cache.
* Purchase order: allowed modifying product, unit, tax and discount of a validated order line in edit mode, as for sale orders.

#### Quality

* Control entry: kept the link to the original record when selecting a control plan.
* Quality: removed frequently updated records from the cache.

#### Sale

* Sale: fixed configurator edition setting (enableConfiguratorEdition) not being enforced when editing a configurator from a sale order line.
* Sale order: fixed adding a pack when a price list line replaces the unit price with a fixed amount.
* Sale order/Purchase order: fixed order lines not being archived when the order is archived.
* Sale order: fixed line number display in sale order report based on sale config.
* Sale order: fixed discount amount increasing on every qty change when the sale order is in A.T.I. but not the product.

#### Stock

* Stock: removed frequently updated records from the cache.
* Stock move: fixed automatic tracking number selection (FIFO/LIFO) assigning the same tracking number to multiple delivery order lines, blocking the delivery.
* Stock: fixed the average price of the destination location being divided by the unit conversion coefficient when a stock move line is entered in a unit other than the product stock unit.
* Stock move: fixed incorrect stock being created at the source location when planning a move with a tracking number that has no stock there.
* Inventory line: fixed issue of the saved real quantity differs from the displayed quantity and exceeds the configured decimal precision.
* Demo data: fixed inventory lines rejected on import, leaving products sold without initial stock.
* Inventory: fixed wrong stock update when the product unit differs from the stock location line unit.
* Stock: fixed archived planned stock move lines not being deleted when a planned stock move is cancelled.

#### Supply Chain

* Stock move: fixed incorrect unit price on delivery lines when the sale order is in ATI.
* Supplychain: removed frequently updated records from the cache.
* Sale order: added missing French translations for the estimated packagings panel, its helper and the manufacturing orders panel.

#### Talent

* Talent: removed frequently updated records from the cache.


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

---

Removed cacheable="true" from the following domains:
- ProjectBatch

#### Purchase

Removed cacheable="true" from the following domains:
- PurchaseRequest

#### Quality

Removed cacheable="true" from the following domains:
- ControlEntry
- ControlEntryPlanLine
- ControlEntrySample

ControlEntryPlanLine was also declared cacheable="true" by the axelor-production
extension of the domain. Since the last declaration site wins when domains are
merged, the attribute had to be removed there too for the change to take effect.

#### Sale

ConfiguratorCheckServiceImpl now has an explicit constructor requiring AppSaleService, removing
its implicit no-arg constructor. Any custom module extending ConfiguratorCheckServiceImpl (or
its axelor-supplychain/axelor-production subclasses) and calling super() with the old signature
must update its constructor to accept and forward AppSaleService.

#### Stock

Removed cacheable="true" from the following domains:
- PartnerProductQualityRating

---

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

---

Removed cacheable="true" from the following domains:
- PurchaseRequest

#### Talent

Removed cacheable="true" from the following domains:
- Appraisal
- JobApplication
- JobPosition
- TrainingRegister
- TrainingSession

## [9.1.7] (2026-09-03)

### Fixes
#### Base

* Base: removed inappropriate query-cache flags on message recipient resolution and map group queries.
* Base: cleaned up hand-rolled per-instance caches and mutable service state to prevent potential cross-request data mix-ups.
* Research request: fixed the Search button staying disabled when only a date criterion is set.
* Map: restored the display of partners, leads, opportunities and tours on the map.
* Product: fixed price fields and product information not displayed on the product form when the 'product by company' configuration is disabled while fields are still selected.
* Base: removed frequently updated records from the cache.
* App base: fixed export objects action failing with a file storage validation error.
* Base: migrated internal caches (unit conversion, printing template factory, geocoding) to the tenant-aware cache API.
* Fix separate-thread controller tool discarding the callable result, preventing the global budget export file from being downloaded

#### Account

* Payment session: fixed the amount imputed on the invoice move line when a credit note partially compensates an invoice.
* Account: made the AccountManagement entity cacheable so its cacheable finder is effective.
* Account config: fixed wrong factor partner configured in demo data.
* Accounting report type: added missing export accounting report types in GBR localization.
* Custom accounting report: fixed wrong line and period numbering that could appear when several reports are generated on the same server.
* Invoice: fixed form view titles for customer and supplier invoices/credit notes.
* Accounting report: fixed move line with partial lettering not displayed in 'Partner general ledger'.
* Analytic move line: fixed the reverse analytic line losing its negative sign when the analytic distribution is recomputed, which doubled the distributed amount.
* Fixed asset: improved performance on fixed asset, depreciation and tax payment records by no longer caching data that changes frequently.
* Fiscal year period: fixed an issue where closing a fiscal period could display accounting entries and anomaly counts belonging to another company or tenant.
* Accounting batch: fixed the cut off batch generated move lines being grouped by account only, ignoring the analytic distribution.

#### Bank Payment

* Bank payment: migrated the bank reconciliation exchange rate cache to the tenant-aware cache API.
* Bank reconciliation: fixed the move line selector and the reconcile dashlet offering move lines of both directions instead of only the opposite direction of the statement line.

#### Budget

* Budget distribution: fixed 'Amount is invalid' error when consulting the budget imputation of a move generated from a supplier refund.
* Budget: improved performance on budget distribution records by no longer caching data that changes frequently.

#### Contract

* Contract: removed frequently updated records from the cache.

#### CRM

* Lead: fixed status, linked partner and 'Converted' indicator being copied when duplicating a converted lead.

#### Fleet

* Fleet: removed frequently updated records from the cache.

#### Human Resource

* Human resource: removed frequently updated records from the cache.

#### Production

* Cost sheet: fixed indirect costs still being computed when cost sheet group management is disabled, and the indirect line showing the cost sheet group code and name in swapped fields.
* Manufacturing order: fixed the outsourcing declaration pop-up displaying no component when consumed products are managed on phases.
* Manuf order: fixed manuf order planning to take into account machine's planning too.
* Manufacturing order: fixed partial-production unit cost and produced ratio being computed against the wrong quantity, including tracking-number reserve lines and per-piece human resource cost.

#### Stock

* Stock: fixed average price precision loss when updating a stock location after changing the product's stock unit.
* Stock: fixed timeout when printing a stock location with large quantities in stock.
* Stock: removed the ineffective query-cache hint on the stock location future quantity computation.
* Customs code nomenclature: updated demo data to the 2026 Combined Nomenclature (NC8).
* Stock move: fixed real quantity, net mass and quantity remaining to package not correctly filled on backorder lines generated from a partially realized stock move.

#### Supply Chain

* Stock move line: fixed the 'Change allocated qty' wizard which reset the entered quantity to zero instead of allocating it.
* Purchase order: fixed 'Cancel receipt' not cancelling realized receipts, and handled re-validating a previously cancelled receipt.
* Stock move: fixed error when processing a delivery note generated from a sale order for service products without a stock unit.


### Developer

#### Base

Caching conformity clean-up (tech-debt / future-proofing) across several services:

- axelor-supplychain MrpServiceImpl: reset() now clears the per-run in-memory state
  (stockLocationList, productMap, productMapToBeAssigned, processedMrpForecastIdSet, currentLevel)
  so a reused instance no longer carries data over from a previous calculation.
- axelor-stock InventoryLineServiceImpl: presenceCache and valuationTypeCache migrated from
  com.google.common.cache to the tenant-aware com.axelor.cache.AxelorCache / CacheBuilder API.
- axelor-production ManufOrderServiceImpl: defaultBomCache is no longer an instance field; it is
  a traversal-local map threaded through the recursion. Signatures of the protected methods
  getDefaultBOMCached and generateChildMOs now take an extra Map<Long, BillOfMaterial> parameter,
  and a protected getToConsumeSubBomList overload with that parameter was added.
- axelor-cash-management ForecastRecapServiceImpl: invoiceStatusMap is now a tenant-aware
  AxelorCache with a loader; the protected fetchAvailableStatusMap() method was replaced by
  fetchAvailableStatusList(Integer).
- axelor-crm CrmReportingServiceImpl: removed the mutable "query" field; the query string is now
  a local StringBuilder. The protected prepareQuery method now returns a String and addParams now
  takes the StringBuilder as first parameter.

---

Removed cacheable="true" from the following domains:
- File
- GlobalTrackingLog
- GlobalTrackingLogLine
- MailMessage

---

Migrated the static Guava caches of UnitConversionServiceImpl (unitConversionCache),
PrintingGeneratorFactoryProviderImpl (CACHE) and MapServiceImpl (GEOCODE_CACHE) from
com.google.common.cache to the sanctioned com.axelor.cache.AxelorCache / CacheBuilder API.

These caches are now tenant-aware by default. UnitConversionServiceImpl.getKey no longer
prepends the tenant identifier manually since isolation is handled by the cache.
MapServiceImpl.GEOCODE_CACHE uses nonTenantAware() as geocoding results are tenant-agnostic.

#### Account

PeriodServiceAccountImpl is a @Singleton but stored the per-request closing result (list of moves
and anomaly count) in scalar instance fields, which a concurrent close() from another tenant/user
could overwrite (cross-tenant leak) with unbounded memory growth.

The result is now stored in a tenant-aware com.axelor.cache.AxelorCache keyed by period id (bounded
and expiring), so each closing keeps its own moves / anomaly count.

API changes (PeriodServiceAccount): getMoves() and getAnomalyCount() now take the Period as a
parameter (getMoves(Period) / getAnomalyCount(Period)). The moves / anomalyCount instance fields
were removed.

#### Bank Payment

Replaced the com.google.common.cache Guava cache used for currency conversion rates in
BankReconciliationReconciliationServiceImpl (exchangeRateCache) with the sanctioned
com.axelor.cache.AxelorCache / CacheBuilder API (tenant-aware by default), keeping the same
bounds (maximumSize=100, expireAfterWrite=10min). No functional change.

---

Changed the BankReconciliationDomainService.createDomainForMoveLine to use a BankReconciliationLine instead of a BankReconciliation

#### Contract

Removed cacheable="true" from the following domains:
- File
- Invoice
- InvoiceLine

#### Fleet

Removed cacheable="true" from the following domains:
- Vehicle
- VehicleContract
- VehicleCost
- VehicleFuelLog
- VehicleRent
- VehicleRepair
- VehicleService
- VehicleServiceLog

#### Human Resource

Removed cacheable="true" from the following domains:
- EmployeeAdvance
- Expense
- ExpenseLine
- ExtraHours
- ExtraHoursLine
- File
- LeaveLine
- LeaveRequest
- LunchVoucherAdvance
- LunchVoucherMgt
- LunchVoucherMgtLine
- PayrollLeave
- PayrollPreparation
- ProjectPlanningTime
- Timesheet
- TimesheetLine
- TimesheetReminder
- TimesheetReminderLine
- TSTimer

Note: `File` was also declared cacheable="true" in axelor-base and axelor-contract
(removed in #117026 / #117028). As the entity declaration is merged across modules and
the last module setting the attribute wins, the three declarations had to be removed for
the entity to actually leave the second-level cache.

#### Production

Added MachineService as parameter of the OperationOrderPlanningInfiniteCapacityServiceImpl's constructor

## [9.1.6] (2026-08-20)

### Fixes
#### Base

* Product: fixed product demo data issue which was showing company specific details after saving it.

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

## [9.1.5] (2026-08-13)

### Fixes
#### Base

* Upgrade to AOP 8.2.3
* Partner: fixed Client Situation report balances not displayed when the partner has no assigned user.
* Price list line: fixed the number of decimals not taken into account when creating a price list line.
* Address: remove geocoding call from repository save to prevent latency and failures on bulk/API saves, reuse HTTP client for map geocoding calls, and cache repeated geocoding lookups.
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
* Account: fixed automatic partner account creation mode not being applied during chart of accounts and demo data installation.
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

## [9.1.4] (2026-07-31)

### Fixes
#### Base

* Partner: fixed registration number cleaning to also strip dots, slashes and hyphens (not just spaces) before validation and SIREN/NIC extraction.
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
* Supplychain: fixed new delivery note generated after editing a confirmed sale order using the original quantity instead of the newly edited one.
* Purchase order line: fixed the 'Invoiced' flag no longer being set when ventilating a direct invoice, since business-project was removed.
* Sale/Purchase: fixed timetable invoicing status and re-invoicing checks breaking after invoice merging.
* Stock move: fixed incoming partial invoices being marked as fully invoiced after ventilation.
* Invoicing and purchase orders: fixed non-deductible taxes being applied to unrelated deductible tax lines.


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

The SaleOrderServiceSupplychainImpl constructor now requires a SaleOrderLineQtyToDeliverService parameter.

---

Changed the protected method signature
`isStockMoveInvoicingPartiallyActivated(Invoice)` to
`isStockMoveInvoicingPartiallyActivated(StockMove)`.

---

`PurchaseOrderLineTaxComputeService#computeAndAddTaxToList` now requires a
`Map<PurchaseOrderLineTax, Set<PurchaseOrderLine>>` argument containing the purchase order lines
that contributed to each aggregated tax line. Custom callers and implementations must collect
and pass this contribution map.

## [9.1.3] (2026-07-17)

### Fixes
#### Base

* User: fixed the password pattern config key after the upgrade to AOP 8.2.
* Fiscal position: fixed wrong tax domain on tax equivalence preventing proper reverse charge setup when replacement tax has a different rate than the original tax.
* User: fixed the password change that no longer worked after the upgrade to AOP 8.2.
* Product model: fixed wrong tab title 'Product' to display 'Product models' when opening a product model form.
* Data backup: fixed AutoImportModelMap using natural keys that are not guaranteed unique and required causing silent data loss on restore.
* Import configuration: fixed not null violation of data file on import configuration while using S3 storage.
* Partner: fixed 'Fill from Sirene API' button triggering name validation before the API fills it.

#### Account

* Accounting batch: fixed the wrong currency amount on the merged move line generated by the 'Accounting cut-off' batch when several move lines are merged into one.
* Invoice: fixed an issue where changing the due date on a draft invoice prevented further editing and left invoice term amounts out of sync with the invoice lines.
* Invoice: fixed a blocking invoice category error when validating with the 'Skip ventilation step' option enabled; the category is now computed automatically before validation.
* Payment session: fixed credit note invoiceTerm staying marked as paid after cancellation.
* Reconcile: fixed wrong remaining amounts on invoice terms and invoices when reconciling multicurrency entries.
* Move template: added a warning at validity check when 'Compute tax at creation' is enabled while the template also contains tax lines.
* Accounting batch: fixed wrong Groovy expression error in DebtRecovery printing template file name.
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
* Purchase request: fixed supplier details not populated on generated purchase order.


### Developer

#### Base

`TaxEquivService#getTaxDomain(TaxEquiv, boolean, boolean)` signature changed to `getTaxDomain(TaxEquiv)`.

---

Password management realigned with the AOP 8.2 flow (AuthService.changePassword): the inline
password fields no longer worked (the platform stopped encrypting transientPassword on save) and
were removed; the platform "Change password" button is used instead.

Removed public API (adapt custom modules): UserService.changeUserPassword /
getPasswordPatternDescription, UserController.validate / validatePassword / generateRandomPassword.

The "password changed" email is now sent from AuthServiceBaseImpl (bound in BaseModule) on any
AuthService.changePassword when User.sendEmailUponPasswordChange is true (admin change + batch,
never self-service); the flag is one-shot. Password complexity is now enforced by the AOP pattern
policy instead of Java.

Configuration migration in axelor-config.properties (rename + enable):
```
# before
user.password.pattern = <regex>
# after
user.password.pattern.enabled = true
user.password.pattern.value = <regex>
```

To keep a clean meta_action table, run:
```sql
DELETE FROM meta_action WHERE name IN (
  'action-user-validate-password',
  'action-user-generate-random-password',
  'action-attrs-user-generate-random-password',
  'action-method-user-generate-random-password'
);
```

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

#### Supply Chain

- PurchaseRequestToPoCreateServiceImpl: added protected `setPurchaseOrderSupplierDetails(PurchaseOrder)` — override and call `super` to populate additional supplier fields on the generated PO.
- PurchaseRequestToPoCreateServiceSupplychainImpl: constructor updated with a new `AccountConfigService` parameter.

## [9.1.2] (2026-07-02)

### Fixes
#### Base

* Upgrade to AOP 8.2.2
* Partner Sirene API: fixed null value in street name computation.
* Data backup: fixed 'Update Import Id' failing for entities with joined table inheritance, and fixed long type fields incorrectly taking the import id value.
* Product: reset revaluation section fields on product copy.
* Partner Sirene API: added missing siren api buttons on grid view of customer and supplier.
* Base: fixed address city selection to show only cities matching the entered zip code.
* Data Backup: fixed backup creation failing when 'Update Import Id' option is enabled for entities using joined inheritance.
* Barcode: fixed EAN_13 barcode type to accept 13-digit serial numbers.
* Updated xsd schema URL to fix a build issue.
* Product: improved performance when editing a product referenced in a large number of price lists.
* Product category: fixed drag and drop in tree view.
* Discount: fixed discount amount not being emptied after changing discount type select
* added missing french translation for 'Template Rules' and 'Routings'.
* Update studio dependency to 4.0.7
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
* Account: fixed SemanticException when using AND operator in Analytic Move Line Query filter.
* Invoice: pre-fill the default account and taxes on invoice lines without a product using the partner's accounting situation.
* Account: fixed reverse-charge VAT lines missing on auto counterpart when supplier has a default expense account.
* Invoice term : fixed readonly condition of due date in form view opening from menu.
* Payment Voucher: display proper error message when cheque deposit journal is not configured.
* Accounting dashboard: fixed error when opening the dashboard caused by invalid date arithmetic in chart queries.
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
* HR: fixed Employee grid not refreshing the contact partner full name inline after editing the form.

#### Production

* Production: fixed stock reservation not requested when planning a Manufacturing Order with 'Auto request qty for manuf orders' enabled.
* Production: fixed sub manufacturing orders being created with zero or negative quantity when sub-component stock covers the requirement.
* Sale order: fixed the error on confirmation when both customerStockMoveGenerationAuto and autoPlanManufOrderFromSO are activated.
* Manuf order: fixed duplicate in and out stock moves while planning manuf orders from diff tabs.
* Manuf order : fixed no session error when partially completing a manufacturing order with tracking number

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
* Stock history update batch: fix the blocking errors raised on a second run over the same period and ensure the stock rotation category is correctly assigned
* Stock depreciation: restrict product selection to stock-managed products.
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

#### Base

Add a new ProductSupplychainServiceImpl that extends ProductServicePurchaseImpl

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

## [9.1.1] (2026-06-18)

### Fixes
#### Base

* Birt report: fixed file not found error and concurrent generation conflicts when printing birt reports.
* Expense: fixed electronic signature failure when the uploaded file has a short filename.
* Product: fixed missing fields when company-specific product configuration is disabled.
* Advance export: fixed language in batch when user is null.
* Account management: prevent duplicate company entries per tax.
* App base: added a separate configuration to activate email sending on stream messages.
* Address: removed the department field.

#### Bank Payment

* Bank reconciliation: fixed wrong translation of warning message when selecting lines.
* Bank order: included the invoice's printedPDF file in the 'Display invoice' document list.
* BANKORDER : allowed multidate for pain.xxx.cfonb160.dco type of BankOrderFileFormat
* Bank order: removed DatatypeConfigurationException, JAXBException and IOException from public method signatures.

#### Production

* Production: fixed configurator-generated ProdProcessLine not inheriting startingDuration, endingDuration, and setupDuration from the WorkCenter, leading to underestimated BOM cost prices.
* Production: fixed tracking number continuity during partial production.

#### Project

* Project: moved 'Dashboard' and 'Activities' into a new panel tab.

#### Purchase

* Call tender: Add checkbox 'Attach file in email'
* Provide feature for Product attribute configuration for call tender
* Call tender: Add a new integer field Delivery time (days)
* Blocking: improved code organization for purchase blocking
* Purchase Requests: fixed an issue where purchase order was not linked with PurchaseRequest
* Call tender : Provided the way to compare the offers (Product attributes by supplier & Suppliers' response by product)
* Call tender need: Added a new html text field description
* Call tender: Added report configuration
* Call tender: Added Button 'Import offer' to import the excel file per supplier.
* Call tender: Split button 'Send call for tenders' into 'Generate emails' & 'Send emails'

#### Stock

* Stock move: fixed logistical forms dashlet showing all logistical forms instead of only those linked to the current stock move.


### Developer

#### Bank Payment

Added MetaFiles as parameter in BankOrderLineOriginServiceImpl constructor
Added MetaFiles as parameter in BankOrderLineOriginServiceHRImpl constructor

---

The following public method signatures were changed to remove checked exceptions JAXBException, IOException, and DatatypeConfigurationException:

- InvoicePaymentMoveCreateService.createInvoicePaymentMove(InvoicePayment)
- InvoicePaymentValidateService.validate(InvoicePayment, boolean)
- InvoicePaymentValidateService.validate(InvoicePayment)
- BankOrderService.validate(BankOrder)
- BankOrderService.generateFile(BankOrder)
- BankOrderValidationService.validateFromBankOrder(InvoicePayment, boolean)
- BankOrderValidationService.realize(BankOrder)
- BankOrderValidationService.validatePayment(BankOrder)
- BankOrderValidationService.confirm(BankOrder)
- BankOrderFileService.generateFile()
- BankOrderFile00800101Service.generateFile()
- BankOrderFile00800102Service.generateFile()
- BankOrderFile00100102Service.generateFile()
- BankOrderFile00100103Service.generateFile()
- BankOrderFileAFB160DCOService.generateFile()
- BankOrderFileAFB160Service.generateFile()
- BankOrderFileAFB320XCTService.generateFile()
- BatchBankPaymentService.createBankOrder(Batch)
- BatchBankPaymentService.createBankOrderFromPaymentScheduleLines(Batch)
- BatchBankPaymentService.createBankOrderFromMonthlyPaymentScheduleLines(Batch)

#### Purchase

The `PURCHASE_BLOCKING` constant has been moved from `axelor-base` to `axelor-purchase` module
for better modularity.

**Migration:** No action required. The entity package remains `com.axelor.apps.base.db.Blocking`,
so existing imports continue to work.

---

- PurchaseRequestServiceImpl consturctor is updated to introduce PurchaseRequestToPoCreateService

## [9.1.0] (2026-06-15)

### Features

#### Base
* App base: added a dedicated configuration to enable email sending on stream messages.
* Product: added an option to conditionally display the Safety panel, and kept the company-specific panel visible even when no field is configured.
* Partner: made the trading name available on the partner view (shared with the Intervention module).

#### Account
* Payment voucher: added a button to compute the total amount.
* Move lines: added a summary bar on the grid and allowed editable selection of analytic move lines.
* Closure assistant: disclosed additional information on the compute result screen.

#### Bank Payment
* Bank order: allowed multidate for the `pain.xxx.cfonb160.dco` file format.

#### Human Resource
* Leave request: added new leave units (business day, calendar day).

#### Mobile Settings
* Added configurations to control stock move display and tracking number validation on the mobile app.

#### Maintenance
* Added preventive maintenance management: an automatic generation batch (with anticipation days) and maintenance bills of materials with component management.
* Integrated maintenance manufacturing orders into MRP, including in-progress orders.

#### Production
* Production process: added hazard phrase management on the process and its lines.

#### Project
* Project: moved 'Dashboard' and 'Activities' into a dedicated panel tab to speed up form loading.

#### Purchase
* Call for tenders: reworked offer sending — split 'Send call for tenders' into 'Generate emails' and 'Send emails', with an option to attach a file to the email.
* Call for tenders: added offer import from an Excel file per supplier, and offer comparison views with charts (product attributes by supplier, suppliers' response by product).
* Call for tenders: added report configuration and product attribute configuration.
* Call for tenders need: added an HTML description field and a 'Delivery time (days)' field.
* Purchase order line: added a pricing process triggered on product change.

#### Sale
* Sale order line: added a reference to the main sale order on its sub-lines.
* Sale / purchase order: made the 'Show Lines' action respect the grid selection on quotation grids.

#### Stock
* Added a stock depreciation feature.
* Stock move: added barcode management.
* Inventory: added an option to block stock moves during an ongoing inventory.
* Stock move report: take into account the title lines coming from the sale/purchase order.

#### Supply Chain
* MRP: added options to exclude a product family or category from MRP, and take planned manufacturing-order stock moves into account.

### Changes

#### Base
* Address: removed the department field.
* Company / workshops: replaced the stock location list with a dashlet.
* Removed the tag automatically set from the company/trading name configuration.

#### Account
* Account management: changed the unique constraint to be company-specific.

#### Sale
* Sale order: removed the obsolete global-discount field.

#### Stock
* Stock move line: automatically fill the perishable and warranty settings.
* Stock correction: added a control when validating during an ongoing inventory on the same stock location.

#### Production
* Manufacturing order: optimized the process and added a warning when starting an operation or a manufacturing order.

#### Supply Chain
* Purchase order: set the intercompany flag on generated purchase orders.
* Mass invoicing: grouped the menu entries.
* Sale order: convert sale orders with sub-lines into a stock move.

### Fixes

#### Base
* Product: fixed product creation when the serial number already exists.
* Partner: fixed the address retrieved from the SIRENE API.

#### Account
* Move / move line: fixed several display and computation issues (consistent partner display, amount-remaining recalculation, VAT system on tax-account change, hiding 'Generate tax lines' for incompatible origins).
* Reconciliation: fixed reconciliation of tax move lines when no partner is set on OD moves.
* Journal: fixed the sequence not being imported on newly generated company journals.
* Period: fixed anomaly handling during the close process.
* Payment voucher: fixed moves flagged as ignored in debt recovery being wrongly excluded.

#### Bank Payment
* Bank order: fixed SEPA file generation to use the company currency amount.
* Bank reconciliation: prevent editing a move line linked to a validated bank reconciliation.
* Payment session: fixed payment moves not being generated in some bank-order auto-confirmation cases.

#### CRM
* Catalog: fixed the email form not opening after sending an email.

#### Human Resource
* Timesheet line: fixed several issues (activity when the product is missing, computation, product check, missing editor buttons).
* Expense: fixed product creation with category-based sequencing.

#### Production
* Manufacturing order: fixed stock move price and WAP computation when finishing, outsourcing cost, and order merging.
* Cost sheet: fixed human cost valuation and now include same-day realized moves in the ratio.
* Production process: fixed BOM decimals on phases and work center duration/changes (including configurator-generated lines).
* CBN process: fixed NPEs occurring during the net requirements calculation.
* Sale order line: fixed sub-line generation for deep BOM levels and NPEs on BOM change.

#### Project
* Project / task templates: fixed custom field behavior and task template time fields.

#### Purchase
* Purchase request: fixed purchase order generation/linking and added a company check to prevent an NPE.

#### Sale
* Sale order: fixed the 'Recalculate Prices' button resetting prices to zero, the product code being overwritten on regeneration, the configurator copy, and an NPE on customer product display.

#### Stock
* Stock move: fixed the available status and future-quantity computations (including the split tracking number configuration) and an NPE on creation.
* Inventory: fixed an NPE when exporting to CSV.

#### Talent
* Fixed the job application form.

#### Intervention
* Fixed intervention generation from a contract.

[9.1.16]: https://github.com/axelor/axelor-open-suite/compare/v9.1.15...v9.1.16
[9.1.15]: https://github.com/axelor/axelor-open-suite/compare/v9.1.14...v9.1.15
[9.1.14]: https://github.com/axelor/axelor-open-suite/compare/v9.1.13...v9.1.14
[9.1.13]: https://github.com/axelor/axelor-open-suite/compare/v9.1.12...v9.1.13
[9.1.12]: https://github.com/axelor/axelor-open-suite/compare/v9.1.11...v9.1.12
[9.1.11]: https://github.com/axelor/axelor-open-suite/compare/v9.1.10...v9.1.11
[9.1.10]: https://github.com/axelor/axelor-open-suite/compare/v9.1.9...v9.1.10
[9.1.9]: https://github.com/axelor/axelor-open-suite/compare/v9.1.8...v9.1.9
[9.1.8]: https://github.com/axelor/axelor-open-suite/compare/v9.1.7...v9.1.8
[9.1.7]: https://github.com/axelor/axelor-open-suite/compare/v9.1.6...v9.1.7
[9.1.6]: https://github.com/axelor/axelor-open-suite/compare/v9.1.5...v9.1.6
[9.1.5]: https://github.com/axelor/axelor-open-suite/compare/v9.1.4...v9.1.5
[9.1.4]: https://github.com/axelor/axelor-open-suite/compare/v9.1.3...v9.1.4
[9.1.3]: https://github.com/axelor/axelor-open-suite/compare/v9.1.2...v9.1.3
[9.1.2]: https://github.com/axelor/axelor-open-suite/compare/v9.1.1...v9.1.2
[9.1.1]: https://github.com/axelor/axelor-open-suite/compare/v9.1.0...v9.1.1
[9.1.0]: https://github.com/axelor/axelor-open-suite/compare/v9.0.11...v9.1.0
