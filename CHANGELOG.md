## [8.4.41] (2026-12-04)

### Fixes
#### Base

* Tax line: fixed the name and full name of a tax line without a value, and they no longer load the base app configuration.

#### Account

* Invoice: fixed the invoice terms keeping the old bank details when the bank details, the partner or the payment mode of the invoice changed.


### Developer

#### Base

`AppBaseServiceImpl#getNbDecimalDigitForTaxRate()` no longer calls `getAppBase()`: it reads only the
`nbDecimalDigitForTaxRate` value, without triggering a flush, and returns `DEFAULT_NB_DECIMAL_DIGITS`
when there is no base app configuration or no value. Overrides must keep this behaviour, as the
method is called from the computed name and full name of `TaxLine`.

#### Account

- Added `updateInvoiceTermsBankDetails(Invoice)` to `InvoiceTermService`.
- Added `action-invoice-method-update-invoice-term-bank-details` at the end of the action group
  `action-group-account-invoice-partner-onchange-client`.
- Added `action-invoice-method-update-invoice-term-bank-details` at the end of the action group
  `action-invoice-group-payment-mode-onchange`.

## [8.4.40] (2026-11-27)

### Fixes
#### Base

* Upgrade to AOP 7.4.15

#### Account

* Invoice: fixed delivery address displaying the billing address on read-only invoices.

#### Bank Payment

* Bank reconciliation: fixed the analytic distribution template of the bank reconciliation line being ignored when validating the reconciliation.

#### Stock

* Stock move: fixed total without tax not updated.


### Developer

#### Bank Payment

Added `MoveLineComputeAnalyticService` and `AnalyticLineService` as constructor parameters of
`BankReconciliationValidateService`.

## [8.4.39] (2026-11-13)

### Fixes
#### Base

* Upgrade to AOP 7.4.14

#### Production

* Manufacturing order: fixed stock moves and operations of merged manufacturing orders staying planned.

#### Sale

* Sale order : the order lines generated from a quotation no longer inherit the cumulated ordered quantity of the quotation line, the ordered quantity is only displayed on quotation lines, and the deletion of a line coming from the quotation stays blocked with a dedicated message.

#### Supply Chain

* Invoice: fixed the ventilation error on an invoice line whose unit is converted into the stock move unit with a formula based on the product.
* Timetable: fixed lines marked as invoiced before their invoice was ventilated and lines that could not be invoiced again after their invoice was cancelled.


### Developer

#### Supply Chain

Script to fix existing timetable lines:

```sql
UPDATE supplychain_timetable t SET invoiced = false
FROM account_invoice i
WHERE t.invoice = i.id AND t.invoiced = true AND i.status_select IN (1, 2);

UPDATE supplychain_timetable t SET invoiced = false, invoice = NULL
FROM account_invoice i
WHERE t.invoice = i.id AND i.status_select = 4;
```

## [8.4.38] (2026-10-30)

### Fixes
#### Base

* Unit conversion: improved performance by not loading the unit conversion list when both units are the same.

#### Sale

* Opportunity: the quotation generated from an opportunity now gets the default comments of the customer, as a quotation created directly.

## [8.4.37] (2026-10-16)

### Fixes
#### Bank Payment

* Bank reconciliation: fixed bank statements reconciled through the include other bank statements option staying in the bank statement selection list, and unreconciled bank statements not coming back into it.
* Bank reconciliation: fixed matching not verifying the debit/credit direction between the statement line and the move line (manual and automatic).


### Developer

#### Bank Payment

Added the BankStatementValidateService as parameter in the BankReconciliationLineUnreconciliationServiceImpl's constructor

## [8.4.36] (2026-10-01)

### Fixes
#### Bank Payment

* Bank reconciliation: fixed the move line selector and the reconcile dashlet offering move lines of both directions instead of only the opposite direction of the statement line.

#### Stock

* Stock move: fixed real quantity, net mass and quantity remaining to package not correctly filled on backorder lines generated from a partially realized stock move.


### Developer

#### Bank Payment

Changed the BankReconciliationDomainService.createDomainForMoveLine to use a BankReconciliationLine instead of a BankReconciliation

## [8.4.35] (2026-09-17)

### Fixes
#### Account

* Payment session: fixed the move lines generated on the cash account that could not be reconciled because their amount reconciled was pre-filled at creation.
* Account: fixed reversal distribution percentages resetting to 100% when duplicating an analytic revision.

#### Bank Payment

* Bank reconciliation: fill in the partner and account of the reconciliation line from the generated or reconciled move.

#### Production

* Production: sub manufacturing orders are now sized from the parent manufacturing order quantity to produce.

#### Sale

* Sale order: fixed adding a pack when a price list line replaces the unit price with a fixed amount.

#### Stock

* Stock move: fixed incorrect stock being created at the source location when planning a move with a tracking number that has no stock there.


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

#### Production

ProductionOrderSaleOrderMOGenerationService, SaleOrderLineMOGenerationService and SaleOrderLineMOGenerationSingleLineService: `generateManufOrders()` signature updated — removed the `BigDecimal grossQtyRequested` parameter.

## [8.4.34] (2026-09-03)

### Fixes
#### Base

* Fix separate-thread controller tool discarding the callable result, preventing the global budget export file from being downloaded

#### Account

* Accounting report type: added missing export accounting report types in GBR localization.
* Accounting report: fixed move line with partial lettering not displayed in 'Partner general ledger'.

#### Stock

* Stock: fixed average price precision loss when updating a stock location after changing the product's stock unit.

## [8.4.33] (2026-08-13)

### Fixes
#### Base

* Upgrade to AOP 7.4.13
* Price list line: fixed the number of decimals not taken into account when creating a price list line.

#### Account

* Invoice term: fixed bank details wrongly required with outgoing Direct debit / IPO / Exchanges payment modes.
* Invoice: fixed a zero-amount supplier invoice (created from mixed stock moves) being blocked at ventilation with a misleading 'already been paid' error.

#### Bank Payment

* Payment session: fixed missing file error issue on bank order confirmation.

#### Budget

* Budget: fixed 'Compute budget distribution' failing with an arithmetic error when the budget key covers an amount that does not divide evenly, and fixed a stray unallocated cent left on the last budget line in that case.

#### Supply Chain

* Stock move: fixed the invoicing status staying at 'Not invoiced' after ventilating a supplier invoice that was manually linked to the stock move without invoice lines generated from it.

## [8.4.32] (2026-07-31)

### Fixes
#### Base

* Tax line: fixed error when computing full name.

#### Account

* PaymentReminder: settled invoice terms still printed on the PDF (missing amount_remaining filter)
* Accounting report: fixed wrong values when the acquisition date of fixed asset is equal to the report start date for report type 'Summary of gross values and depreciation'.
* Account: fixed missing reported-balance lines for some partners when closing annual accounts with partner allocation enabled.
* MoveLine: fixed VAT system priority to check supplier's VAT on delivery before account's VAT system.
* Invoice: fixed temporary files created outside the upload directory when reprinting invoice copies.
* Account: fixed invoice terms remaining unavailable in a new payment session after payment reversal, unreconciliation, or unlettering.

#### Bank Payment

* Bank statement line: fixed BIRT report being empty when bank statement line tables have different physical column orders.

#### Production

* Product: fixed the access to the parent bill of material from the 'Where-used list' dashlet.
* Sale order line: fixed the domain on production process field to filter by company.

#### Sale

* Sale order: fixed manually edited delivery/invoicing address text being overwritten on every save.

#### Stock

* Stock: preserved the last average price when normally depleting stock.
* StockMove: reset fullySpreadOverLogisticalFormsFlag when a LogisticalForm is deleted or set back to draft.

#### Supply Chain

* Mass stock invoicing: Set fiscal position from partner when invoicing a standalone stock move.
* Purchase request: fixed supplier details not populated on generated purchase order.


### Developer

#### Production

Changed SaleOrderLineDomainProductionService.getProdProcessDomain parameters from (saleOrderLine) to (saleOrderLine, saleOrder).

#### Stock

WeightedAveragePriceService: added resetAvgPriceForProducts(Set<Long> productIds).
Constructors of StockMoveServiceImpl, StockMoveServiceSupplychainImpl, and StockMoveServiceProductionImpl now require WeightedAveragePriceService.

---

-- Script to update fully_spread_over_logistical_forms_flag field to keep consistent data. Please check data before applying.
UPDATE stock_stock_move sm
SET fully_spread_over_logistical_forms_flag = FALSE
WHERE sm.fully_spread_over_logistical_forms_flag = TRUE
  AND NOT EXISTS (
    SELECT 1
    FROM stock_stock_move_line sml
    JOIN stock_logistical_form_line lfl ON lfl.stock_move_line = sml.id
    JOIN stock_logistical_form lf ON lf.id = lfl.logistical_form
    WHERE sml.stock_move = sm.id
      AND lf.status_select = 3
  );

#### Supply Chain

- PurchaseRequestServiceSupplychainImpl: constructor updated with a new `AccountConfigService` parameter.

## [8.4.31] (2026-07-17)

### Fixes
#### Base

* Fiscal position: fixed wrong tax domain on tax equivalence preventing proper reverse charge setup when replacement tax has a different rate than the original tax.
* Product model: fixed wrong tab title 'Product' to display 'Product models' when opening a product model form.
* Data backup: fixed AutoImportModelMap using natural keys that are not guaranteed unique and required causing silent data loss on restore.
* Partner: fixed 'Fill from Sirene API' button triggering name validation before the API fills it.

#### Account

* Accounting batch: fixed the wrong currency amount on the merged move line generated by the 'Accounting cut-off' batch when several move lines are merged into one.
* Invoice: fixed an issue where changing the due date on a draft invoice prevented further editing and left invoice term amounts out of sync with the invoice lines.
* Payment session: fixed credit note invoiceTerm staying marked as paid after cancellation.
* Reconcile: fixed wrong remaining amounts on invoice terms and invoices when reconciling multicurrency entries.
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

* Production: fixed sub manufacturing orders being created with zero or negative quantity when sub-component stock covers the requirement.
* Prod process: fixed filter on stock location of residual product and produced product fields.

#### Supply Chain

* Stock move: fixed error when invoicing stock moves for service products without a stock unit.
* Sale/Purchase order: fixed merge quotations action allowing to merge a single quotation.


### Developer

#### Base

`TaxEquivService#getTaxDomain(TaxEquiv, boolean, boolean)` signature changed to `getTaxDomain(TaxEquiv)`.

#### Account

- Added InvoiceTermRecordService as a constructor parameter to InvoiceTermServiceImpl.
- Removed the unused InvoiceTermService constructor parameter from InvoiceTermRecordServiceImpl.
- Added new method boolean checkIfAmountCustomizedInvoiceTerms(List<InvoiceTerm>) to the InvoiceTermService.

#### Production

- SaleOrderLineMOGenerationSingleLineService: `generateManufOrders()` signature updated — added `BigDecimal grossQtyRequested` parameter.
- SaleOrderLineMOGenerationService: `generateManufOrders()` signature updated — added `BigDecimal grossQtyRequested` parameter.
- ProductionOrderSaleOrderMOGenerationService: `generateManufOrders()` signature updated — added `BigDecimal grossQtyRequested` parameter.

## [8.4.30] (2026-07-02)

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
* Account: fixed reverse-charge VAT lines missing on auto counterpart when supplier has a default expense account.
* Invoice term : fixed readonly condition of due date in form view opening from menu.
* Payment Voucher: display proper error message when cheque deposit journal is not configured.
* Move line: fixed the display of the company currency in grid views and form.
* Move: fixed financial discount miscalculated on manual journal entries with reverse-charge (intra-EU / import) VAT.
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

#### Production

* Manuf order: fixed duplicate in and out stock moves while planning manuf orders from diff tabs.

#### Sale

* Sale order: fixed global discount changes not being applied to the order lines, so the per-line discounts (and the discounts carried to the invoice) are now recomputed when the global discount type or amount changes.
* Sale order: on the editable sale order line grid, the discount type and discount amount fields are now correctly set as read-only according to the global discount management.
* Sale order: fixed add line from configurator button not available on confirmed sale order being edited.
* Sale order: made the per-line discount fields read-only in the editable grid when a global discount is set on the order, consistently with the form view.
* Sale dashboard: fixed inconsistencies between charts due to incorrect date bounds, missing company filter, and non-YTD comparison in turnover charts.

#### Stock

* Product: fixed stock indicators to show variants stocks for product model.
* Tracking number: fixed error when creating new tracking number from menu.
* Stock rules: fixed wrong refill type filter when product by companies feature is enabled.

#### Supply Chain

* Sale: fixed mass invoicing to process only selected customer deliveries.
* Sale order: fixed deletion of a sale order line failing when a canceled stock move line still referenced it.
* Purchase: fixed mass invoicing to process only selected delivery receipts.
* MRP: fixed issue with deleted record reappearing in draft status after refresh.
* Purchase order: fixed invoice generation allowed on a totally invoiced purchase order.
* Supplychain: fixed MRP Family not grouping purchase proposals when demands fall exactly on the day window limit.
* MRP: fixed duplicate sales forecast lines in MRP result.


### Developer

#### Account

- MoveLineConsolidateService: modified findConsolidateMoveLine method signature, changed first parameter from Map<List<Object>, MoveLine> map to Map<List<Object>, List<MoveLine>> map.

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

## [8.4.29] (2026-06-18)

### Fixes
#### Base

* Upgrade AOP version to 7.4.12
* Birt report: fixed file not found error and concurrent generation conflicts when printing birt reports.
* Expense: fixed electronic signature failure when the uploaded file has a short filename.

#### Bank Payment

* Bank reconciliation: fixed wrong translation of warning message when selecting lines.
* Bank order: included the invoice's printedPDF file in the 'Display invoice' document list.

#### Stock

* Stock location: fixed poor performance of stock location value's formula.


### Developer

#### Bank Payment

Added MetaFiles as parameter in BankOrderLineOriginServiceImpl constructor
Added MetaFiles as parameter in BankOrderLineOriginServiceHRImpl constructor

## [8.4.28] (2026-06-11)

### Fixes
#### Base

* Partner: preserve isProspect, isCustomer and isSupplier flags when filling from Sirene API.
* Invoice: fixed concurrent BIRT PDF generation causing file error when multiple users ventilate invoices simultaneously.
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
* Stock correction: fixed error when validating a stock correction for non stock managed product.

#### Supply Chain

* Sale order: removed duplicated AppBaseService parameter in SaleOrderOnChangeSupplychainServiceImpl̀ constructor.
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

#### Supply Chain

Added `InvoiceGlobalDiscountService` as parameter in `StockMoveInvoiceServiceImpl` constructor.
Added `computePriceBeforeGlobalDiscount(GlobalDiscounter)` method to `InvoiceGlobalDiscountService` interface.

---

Added `InvoiceGlobalDiscountService` as parameter in `SaleOrderInvoiceServiceImpl` constructor.
Added `computePriceBeforeGlobalDiscount(GlobalDiscounter)` method to `InvoiceGlobalDiscountService` interface.

---

Removed duplicated AppBaseService parameter in `SaleOrderOnChangeSupplychainServiceImpl̀` constructor.

## [8.4.27] (2026-05-28)

### Fixes
#### Base

* Update Axelor Open Platform to 7.4.11
* Partner: fixed missing name of panel-dashlets.
* Mailing list message: fixed 'My Mailing lists' visibility to limit users from viewing non-shared mailing lists.

#### Account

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
* FEC Import: fixed reconcile group imported when validation is not activated or anomaly encountered, and orphaned reconcile groups are now deleted.

#### Helpdesk

* Client portal / Ticket: fixed resolved tickets filter which uses invalid statusSelect field in client portal dashboard.
* Ticket: fixed end date is not being set when resolving the ticket.

#### Marketing

* Campaign: fixed emailing report panel always visible regardless of emailing boolean.

#### Production

* Production: fixed internal server error on manufacturing dashboard.
* Sale order: fixed the sale order line price when BOM is exploded into details.

#### Purchase

* Purchase order: fixed stock moves fragmented when line stock location is empty.
* Purchase request: fixed missing translation on generated purchase orders tab title.

#### Sale

* Sale order pricing: pricing scale values are no longer overwritten by the standard line recomputation on change or save.
* Sale order: fixed end of pack line is not inherited on the sale order when 'Split quotations and orders' is activated.

#### Stock

* Stock: fixed inventory validation not updating the last inventory date and quantity on sub-location stock lines.
* Stock: fixed Stock financial data report history lookup causing severe slowdown and incorrect zero-quantity valuation snapshots.

#### Supply Chain

* Sale order: fixed bad injection of InvoiceServiceSupplychainImpl instead of interface in SaleOrderInvoiceServiceImpl.


### Developer

#### Account

Added MoveLineRepository and ReconcileGroupRepository to FECImporter constructor.

#### Helpdesk

Added TicketStatusService as parameter in ClientViewServiceImpl constructor

#### Sale

- Changed return type of `SaleOrderLinePricingService.computePricingScale` from `void` to `Map<String, Object>`.
- Added `AppBaseService appBaseService` and `SaleOrderLinePricingService saleOrderLinePricingService` in `SaleOrderLineComputeServiceImpl` and `SaleOrderLineComputeSupplychainServiceImpl`.

#### Supply Chain

The constructor of `SaleOrderInvoiceServiceImpl` (and its subclasses `SaleOrderInvoiceContractServiceImpl`, `SaleOrderBudgetServiceImpl`) has changed.
`InvoiceServiceSupplychainImpl invoiceService` has been replaced by two interface-typed parameters:
- `InvoiceService invoiceService`
- `InvoiceServiceSupplychain invoiceServiceSupplychain`

## [8.4.26] (2026-05-13)

### Fixes
#### Base

* Price list: fixed partner price list panel title not reflecting the price list type.

#### Account

* Move: fixed functional origin badge not displayed in form view.
* Closure assistant: fixed error on required fields when creating a new annual closure.
* Payment session: fixed unbalanced accounting move when re-validating a session containing a refund after cancelling a bank order.
* Analytic review: fix detached entity error when reversing many analytic move lines.

#### Business Project

* Business project: fix 'Done' button on task form not updating the task status.

#### Contract

* Contract: prevent enabling grouped invoicing without automatic invoicing.

#### Human Resource

* Message template: fixed demo data import overriding 'Changed password' message template due to importId conflicts in expense templates.

#### Production

* Manuf order: fixed an issue where subcontracting cost was halved on intermediate cost sheets, and removed the restriction blocking partial real quantity changes on outsourcing service stock move lines.
* Production: machine operating duration is now correctly updated when finishing an operation order.

#### Sale

* Sale order: fixed error when adding a title line in sale order line details list.

#### Stock

* Stock move: fixed availability status computed on expected quantity instead of real quantity.
* Stock move: fixed the display of lines with 0 quantity in Picking order BIRT report.
* Stock API: fixed required fields check on realization of supplier stock move when 'Require to fill the shipment information' is enabled.
* Stock move: fixed error on product removal on planned supplier arrival.

#### Supply Chain

* Stock reservation: fixed an issue where the requested reserved quantity was capped on the planned quantity instead of the real quantity when the auto-fill delivery real quantity configuration was enabled.

## [8.4.25] (2026-04-30)

### Fixes
#### Base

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
* Invoice: fixed 'Suppl. Invoices to pay' to include validated advance payment invoices too.
* Accounting batch: fixed opening-only close/open accounts batch failing when generate result move is enabled.
* Move: fixed MappingException when changing payment condition on an unsaved duplicated move.
* Account: add dedicated merge action for customer and supplier credit notes.
* Accounting report: fixed 'DADS report declaration preparatory process' report to work when company's customer account is not configured.
* Payment Session: fixed pagination skipping invoice terms beyond the first page during session validation.
* Account: hide print button in mass entry grid and form views.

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

* Production: fixed NPE and incorrect form displayed when clicking a component node in the BOM tree view.
* Sale order: use AppSaleService to fetch AppSale configuration.
* MRP: included manufacturing orders consuming a product when MRP is filtered on raw materials, so projected stock reflects expected consumption.

#### Purchase

* Purchaser order: fixed migration script which is incorrectly setting amount invoiced to 0 on all purchase orders.
* Purchase: allow editing trading name on draft purchase orders.

#### Quality

* Company: fixed french translation of Quality config button.

#### Sale

* Sale order: fixed multiple quantities check skipped on a new sale order line.
* Sale: fixed performance issue in sale order line loading caused by repeated DI resolution.
* Sale order line: fixed type selection in sale order line when pack management is disabled.
* Sale order line: fixed delivery state hilite regardless of sale order status.
* Sale order : fixed error when adding a pack without any products while editable tree view is activated.

#### Stock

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


### Developer

#### Base

- PartnerGenerateService: modified configurePartner method signature to include a new parameter Map<String, Boolean> partnerTypeData.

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

In `SaleOrderLineBomSyncServiceImpl`, replaced `AppSaleRepository` with `AppSaleService` in the constructor.

#### Stock

- StockLocationUtilsService: removed methods `getStockLocationValue(StockLocation)` and `getStockLocationValue(Long, Long)`.

Script to run:
DELETE FROM meta_action
WHERE name = 'action-stock-location-method-set-stock-location-value';

## [8.4.24] (2026-04-16)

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
* Timesheet: fixed cancel button visibility and editability when related invoice is ventilated.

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

## [8.4.23] (2026-04-02)

### Fixes
#### Base

* Tag: fixed tag domain not filtering by trading name.
* Partner: fixed IBAN validation not enforced on supplier and customer forms.
* Address: fixed possible npe on save of address.
* Address: fixed actionPanel visiblity when creating new record.

#### Account

* Payment session: fixed session total amount decreasing after validation with compensation.
* Payment voucher: fixed moves with 'ignore in debt recovery' not appearing in invoice terms retrieval.
* Accounting report: fixed general balance report displays empty account name and code for moves at new status.
* Accounting report: fixed domain filtering on journal, account and partner fields for custom multi-company reports.
* Invoice: fixed 1 cent gap between reverse charge tax lines.
* Invoice: fixed tax total computation difference with sale order in ATI mode.
* Invoice/Order: fixed warning message wrongly displayed when no tax is needed.
* Accounting entries imported from FEC files now normalize negative debit or credit values.
* Invoice term: fixed missing move line link when creating a new invoice term on a ventilated invoice.
* Period: improved anomaly management during the close process so that moves failing validation are reported instead of blocking the entire closure.
* Accounting entries: fixed the imported amount in currency during FEC imports.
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

#### Supply Chain

* Birt: fixed missing currency unit display on unit price and tax table columns in sale order, invoice, and purchase order reports.
* Sale/Purchase order: fixed advance payment invoice generated with multiple lines instead of a single one in case of same taxes.
* Sale/Purchase order: fixed invoiced amount not cumulating when ventilating multiple invoices.
* Stock move: fixed missing fiscal position on invoices generated from direct stock moves and backorders.


### Developer

#### Base

TagService#getTagDomain now takes an additional TradingName parameter.

#### Account

- PeriodServiceAccountImpl: added TraceBackRepository in constructor.
- PeriodServiceAccount: added new public methods getMoves(), getAnomalyCount(), and getAnomalies(String moveIds, int anomalyCount).
- MoveValidateService: changed accountingMultiple(Query<Move>) return type from void to Pair<List<Move>, Integer>.

#### Bank Payment

Added BankReconciliationLineRepository as parameter in the MoveAttrsBankPaymentServiceImpl constructor

#### CRM

- CatalogService: changed sendEmail(Catalog, Template, List<Partner>) return type from void to Message.

#### Production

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

## [8.4.22] (2026-03-19)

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

#### Business Project

* Business Project: fixed an issue where the project closing control checked for pending receptions even when supplier arrivals management on purchase orders was disabled.
* Invoice: fixed project not being set on invoice lines when generating an advance payment invoice.
* Business Project: fixed issues on financial data when changing assigned user and link invoice to sale order.

#### Contract

* Contract: fixed prorata ratio computation when invoicing period is shorter than invoicing duration.

#### Human Resource

* Timesheet line: fixed activity error when product is not passed.
* Expense: fixed payment move not being generated immediately when the payment mode uses bank order with immediate accounting trigger.
* Timesheet: fixed missing product field in lines generation wizard when activity is disabled.
* Expense type: fixed an error when creating an expense product while product codes are generated from categories.
* Timesheet: fixed wrong computation of timesheet lines generated from leaves for half days.
* ProjectTask/Planning: added sprint planning management on budgeted time change in planning panel

#### Production

* Sale order / Prod process: fix NPE when BoM has no production process.
* Manuf order: fixed error when planning an order that has no operations.
* Sale order line: fixed NPE when changing bill of material outside of tree-editable view.
* Outsourcing purchase orders: fixed supplier selection to only show subcontractors.
* MRP: fixed NPE during CBN process when bill of material or production process is missing.
* Manufacturing order: fixed incorrect subcontracting cost and unit price on outgoing stock move during partial finish.
* Cost sheet: fixed inconsistent human cost valuation during final production cost calculation.
* Manufacturing Order: fixed incorrect unit price computed on outgoing stock move when produced quantity differs from planned quantity.
* Manuf order: fixed an issue where planning a manufacturing order generated multiple consumed stock move lines per tracking number when the bill of materials used a different unit than the product's stock unit.
* Cost sheet: fixed produced ratio when production is declared multiple times on the same day.
* Sale order: fixed an issue where sub-lines of 3rd level and beyond were not generated when selecting a product with a multi-level BOM.
* Production process: fixed number of decimals digits for BOM not taken into account while managing consumed product on phases.
* Production: fixed wrong negative WAP calculation on manufacturing order finish after partial finish.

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
* Stock move: fixed future qty computation to use expected qty instead of real qty.
* Sequence: fixed invalid codeSelect values in demo data CSV preventing import of tracking number sequences and accounting report sequence.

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

#### Business Project

Added AppSupplychainService to BusinessProjectClosingControlServiceImpl contructor

#### Human Resource

TimesheetLineGenerationService.generateLines() now takes an additional boolean showActivity parameter.

---

Added LeaveRequestPlanningService and WeeklyPlanningService in the LeaveRequestComputeLeaveHoursServiceImpl constructor

#### Production

`CostSheetServiceImpl` constructor now requires an additional `StockMoveLineRepository` parameter.

---

`ManufOrderStockMoveService.updatePrices(ManufOrder, BigDecimal)` has been removed.
It is replaced by `updatePrices(ManufOrder, BigDecimal, Set<Long> stockMoveIds)`, which only
processes the outgoing stock moves whose IDs are provided. This prevents re-processing stock
moves already realized in previous partial finishes, which could cause a negative WAP.
Client overrides of the old method must be migrated to the new signature.

#### Project

Script to remove the unused action : 
"DELETE FROM meta_action WHERE name = 'action-project-record-manage-timespent-reset-values';

#### Sale

- Replaced AppBaseService and AppSaleService with ProductSaleDomainService in SaleOrderLineDomainServiceImpl constructor.

#### Stock

- Added StockMoveService to the StockMoveLineServiceImpl constructor.
- Added StockMoveService to the StockMoveLineServiceSupplychainImpl constructor.
- Added StockMoveService to the StockMoveLineProductionServiceImpl constructor.

## [8.4.21] (2026-03-05)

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

#### Business Project

* Invoicing business project: fixed invoicing sequences not being taken into account when generating elements to invoice.
* Move line: fixed missing project on analytic move lines generated during invoicing business project.
* Business project: fixed task template duration not multiplied by sale order quantity when unique task for multiple quantity is enabled.
* Project task: added help tooltips on the percentage dashlets in the time follow-up panel.
* Business project: fixed an error when trying to choose an analytic distribution template.

#### Contract

* Contract: fixed analytic move lines forecast type incorrectly set to order forecast instead of contract forecast.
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
* Sale order: fixed NPE when confirming sale order with production order having no manuf orders.
* Prod process: fixed the product display when the isEnabledForAllProducts boolean is set to true.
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
* Stock move: fixed stock apis' total without tax calculation.
* Stock move line: fixed available quantity not displayed when selecting a tracking number from consumed products.
* Stock location: fixed performance issue causing slow grid loading.

#### Supply Chain

* Invoice: fixed error in invoice generated from stock move.
* Declaration of exchanges: fixed filter on stock move displayed.
* Sale order: fixed subscription sale orders are completed while invoices are still to be generated.
* Invoice: fixed duplicated external reference when invoicing multiple stock moves from the same order.
* Stock reservation: requested reserved quantity is now based on expected quantity instead of real quantity.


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

- Added SolDetailsBomUpdateService in the SaleOrderLineBomServiceImpl constructor

#### Sale

- Added SaleOrderLinePriceService and SaleOrderLineProductService to SubSaleOrderLineComputeServiceImpl constructor.
- Added new method updateSubSaleOrderLineList(SaleOrderLine, SaleOrder) in SubSaleOrderLineComputeService class.

## [8.4.20] (2026-02-19)

### Fixes
#### Base

* Scheduler: fixed batch origin not showing as 'Scheduled' for scheduler jobs.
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
* Bill of material: fixed component product filter to prevent infinite loop error.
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

* Purchase order: fixed received quantities after merging supplier arrivals.
* Sale order: fixed the value of 'Invoiced Amount (excl. tax)' in case of multi-order invoices.
* Sale order: fixes potential permissions issues when generating Purchase order from Sale order.
* Mass stock move invoicing: fixed domain to get filtered invoices when switching from form to grid view.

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

## [8.4.19] (2026-02-05)

### Fixes
#### Base

* Partner : display address type on readonly mode.
* User: fixed the issue with the default value for 'Generate random password'.
* App base: added demo data for 'Sequence increment timeout'.
* Update studio and message dependencies.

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

#### Business Project

* Business Project: fixed customerInvoicePanel to include credit notes generated from the invoice
* Business project: fixed search-filters of project task.

#### CRM

* Opportunity: fixed partner domain to display only customers/prospects.

#### Human Resource

* Timesheet: fixed minutes calculation in timesheet line.
* App timesheet: fixed the form loading issue when there are thousands of timesheets.

#### Production

* BOM printing: fixed priority sorting, sub-BOM indicator, and replaced ProdProcess column with BillOfMaterial
* Manufacturing: fixed wrong cost sheet calculation on partial and complete finish.
* BOM tree: fixed an incorrect quantity in multi-level BOM tree view.

#### Sale

* Sale order: fixed unit price calculation for 'Replace' price lists when quantity falls below the minimum quantity threshold.

#### Stock

* Stock move: fixed grid/form views for saleOrderSet and purchaseOrderSet.
* Stock Location : Remove page break on Birt report.
* Stock location: include virtual sub stock location in list when enabled.
* Stock move line: fixed unit price change at qty change.
* Stock location: fixed valuation discrepancy between form view and financial data report.
* Stock move: fixed wrong reserved qty in stock move and stock details by product.
* Stock move: fixed an error occurring when splitting into 2 a stock move line without quantity.
* Stock move: added english titles for 'delayedInvoice' and 'validatedInvoice' button.
* Inventory: block stock moves when an inventory is in progress on a parent location.
* Stock move: fixed unable to print picking order for stock move with large number of lines from form view.

#### Supply Chain

* Sale order/Purchase order: fixed an error occurring during advance payment generation with title lines.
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

#### Stock

- Added StockLocationService in the StockMoveServiceImpl constructor

## [8.4.18] (2026-01-22)

### Fixes
#### Base

* Partner: fixed the internal server error when creating a contact from a partner.
* Sequence management: added missing French translations.
* Sequence: fixed an error occurring when saving a sequence.
* Sequence management: fixed an error occurring when generating sequence for some models.
* Update Axelor Message to 3.2.4 and Axelor Utils to 3.4.6.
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
* Manuf order: fixed estimated date for in/out stock moves on change of planned dates.

#### Purchase

* Purchase Order Line: Fixed missing Delivery panel for service in PO lines.

#### Sale

* Sale order: updating the delivery address also updates the address in sale order lines.
* Sale order line: fixed the level indicator on change of sale order lines order by drag & drop.

#### Supply Chain

* Sale order: fixed the update of sale order line's delivery address on change of delivered partner.
* Stock move line: fixed the real quantity value when 'autoFillDeliveryRealQty' or 'autoFillReceiptRealQty' is disabled in the Supplychain app.
* Sale order: fixed an issue with sale order editable grid.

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

#### Supply Chain

- Added SaleOrderDeliveryAddressService in the SaleOrderOnChangeServiceImpl constructor

## [8.4.17] (2026-01-08)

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
* Inventory: Corrected PDF printing of inventories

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

## [8.4.16] (2025-12-18)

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
* Budget : set company on budgets generated by budget template.

#### Business Project

* Invoice: fixed customer tax number in invoice generated from invoicing project.

#### Cash Management

* Forecast recap line: fixed the missing bank details in case of sale/purchase order with time tables.

#### Human Resource

* Move line: fixed the value of tax lines and VAT system on move lines generated from expenses.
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

## [8.4.15] (2025-12-04)

### Fixes
#### Base

* Sequence: fixed full name computation on save.
* App base: fixed the display of testing panel.
* Partner: alert the user when using the API Sirene and the key was emtpy in the configuration.
* Account management : fixed fr translation on taxes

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

## [8.4.14] (2025-11-26)

### Fixes
#### Base

* Product: fixed a potential error due to missing product company when generating variant product.

#### Account

* Invoice line: fixed error when opening an invoice line from a sale order line.
* Reconcile : added an error when trying to pay a holdback invoice terms on an invoice with remaining ones

#### Bank Payment

* Bank order line: added a check for missing receiver bank details when registering an expense payment.
* PAYMENTSCHEDULE : The rejectReason field has been fixed so that it no longer accepts string values.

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

#### Stock

- Changed method signature from isStockMoveInvoicingPartiallyActivated(Invoice,StockMoveLine) to isStockMoveInvoicingPartiallyActivated(Invoice) in WorkflowVentilationServiceSupplychainImpl

## [8.4.13] (2025-11-20)

### Fixes
#### Production

* SaleOrderLine: fixed the initialisation of quantity to produce.


### Developer

#### Production

- Added SaleOrderLineComputeQtyService in the SaleOrderLineInitValueService constructor
- Moved the SaleOrderLineInitValueServiceImpl protected method initQty into a new service SaleOrderLineComputeQtyService

## [8.4.12] (2025-11-20)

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

#### Business Project

* Business project: fixed internal server error while changing status.

#### Contract

* Contract: fixed the project domain based on the contarct types.
* Contract: fixed invoicing amounts not translated in french.

#### Human Resource

* Expense API: fixed analytic move line not generated when creating expense line from API.
* Allocation line: fixed the value of project field on new.

#### Production

* SaleOrderLine: fixed the initialisation of quantity to produce.
* Product: fixed cost price and avg price when the product is manufactured for the first time.

#### Project

* Project: fixed the performance issue in project form with many projects linked to a user.

#### Purchase

* Purchase order: fixed purchase order tax configuration when order were automatically generated.

#### Sale

* Sale order import: fixed an error occurring when importing lines with no tax lines.

#### Stock

* Stock correction: fixed the error message related to the tracking number check.
* Bill of material: fixed decimal digit number for bill of material line.
* Stock move: fixed display of currency on the form view in the viewer of 'exTaxTotal'.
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

## [8.4.11] (2025-11-06)

### Fixes
#### Base

* Theme: fixed logo on default theme.
* Account Management: fixed duplicate company selection for product families
* Currency conversion: updated old API for currency conversion.
* Bank details: fixed some iban fields when adding bank details from partner view.

#### Account

* Invoice: keep advance payments empty on validate if user cleared them in draft.
* Invoice: correct due dates with multi‑term payment conditions when Free is enabled on payment conditions
* Reconcile: avoid negative amount when duplicating a reconcile.
* Invoice: fixed an issue where Payment mode on invoice term is changed after the ventiation
* Invoice: fixed shipping date in invoice report.
* FixedAsset: fixed lines amount's after split
* Move line query: fixed selected move lines unreconcilation.

#### Project

* Project: fixed partner informations when generating a project from a sale order.
* Project: fixed project generation when the partner name contains an apostrophe.

#### Stock

* Stock move: fixed title for Customer deliveries invoice button.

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

## [8.4.10] (2025-10-30)

### Fixes
#### Account

* InvoiceTerm/PfpValidateStatus : fixed a technical error by changing the Listener.
* Invoice: fixed the invoice generation.

#### Bank Payment

* BankOrder : fixed the bank code on the cfonb160 format
* Bank reconciliation: improved global performance and UX.
* Bank reconciliation: fixed balances compute takes a lot of time to finish.

#### Supply Chain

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

## [8.4.9] (2025-10-23)

### Fixes
#### Base

* Data backup: fixed field type for 'importId'.
* API SIREN : Fixed error encountered during the data retrieval process for a specific SIRET.
* API SIREN : Change the default sireneUrl.

#### Account

* Invoice/InvoiceTerm: Fixed the change of invoice term's due date after invoice's due date change on a free payment condition.
* Move line: correct number of currency decimal scale in move line grid.
* Accounting report: fixed Aged balance report to use invoice payments instead of invoice terms for accurate balance.
* Move group: Fixed incorrect assignment to pfpValidateStatusSelect.
* Invoice : fixed unpaid filter for advance payment invoices.
* INVOICE / DEBTRECOVERY : Invoice linked to a move having ignoreInDebtRecoveryOk as true are now ignored.
* MOVE/MOVELINE:fixed advanced filter not displayed unless the whole page is refreshed
* PARTNER/PAYMENTCONDITION : Set accounting config default payment condition on partners.
* ACCOUNT : Correct display condition on vatSystemSelect and isTaxRequireOnMoveLine for tax type accounts.

#### Bank Payment

* BankOrder: fixed the technical error when the bank order is not created with all fields due to wrong import.

#### Business Project

* BUSINESSPROJECT : Fixed NPE when emptying the partner on a business project.

#### CRM

* Opportunity : set a default value for team and company and add filter for the team and the assignee user

#### Human Resource

* Expense Line: restrict displayed tasks to 'In progress' projects only.

#### Production

* Manuf Order: fixed issue where parent mo was not filled correctly on multi level planning.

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

## [8.4.8] (2025-10-09)

### Fixes
#### Base

* Product: fixed prices of generated company product variant .
* Abc analysis: fixed color on chart same as table.
* Price list: fixed price list filter in grid views.
* API SIRENE: removed tracking for non-existent fields.
* Update axelor utils dependency to 3.4.4

#### Account

* AnalyticMoveLine: Fixed the amount recompute when changing percentage.
* FEC Import : No longer remove test after '-' from move reference.
* Move: fixed issues where generating a counterpart without saving caused ghost lines, errors, or lost move lines.
* Fixed asset: corrected accounting value calculation with imported depreciation amounts.
* Invoice: Advanced invoice are not generated twice anymore when isVentilationSkipped is activated.
* ANALYTIC: Updated analytic journal select domain method.
* AccountingBatch/CuttOff : fixed the analytic management in cut off batch.

#### Bank Payment

* Move : fixed bank reconciled amount set when we don't have a linked bank reconciliation.
* BANKRECONCILIATION / BANKRECONCILIATIONLINE / BANKSTATEMENT : Now includeOtherBankStatements option only retrieve unreconciled statement lines from the past.

#### Budget

* Budget : fixed the missing compute of all fields after budget line changes
* GlobalBudget/BudgetLevel/Budget : update all amounts when updating budget lines values
* Budget/Invoice/Move/Order : change the budget distribution amount in mono budget when changing line price

#### Human Resource

* Leave Request: Fixed the duration when the 'To Date' field is empty.
* ExpenseLine : Remove action who doesn't exist

#### Mobile Settings

* App mobile settings: fixed deleted modules in web are bugged in mobile.

#### Production

* Manuf order: managed partial consumption in manuf order from consumption button too.
* Bill of material line: correct domain of product field in bill of material line grid.
* Operation order: fixed display condition of 'To invoice' to show only when 'Manage business production' is enable in app manufacturing.

#### Purchase

* Purchase order: fixed error when the supplier is cleared.

#### Quality

* Quality: fixed French translation in Quality improvement form view.

#### Sale

* Sale order: fixed error when customer is cleared.
* Sale order: fixed broken sale order printing when level is not set in sale order lines.

#### Stock

* Product: fixed Stock and Stock history charts to exclude cancelled stock moves and take real qty into account.
* Stock move: fixed shipping coef not working on supplier arrival having purchase order.
* Product: fixed quantity in stock report with correctly converted unit.
* Stock location line: fixed last inventory data not getting updated in details stock location line while validating inventory.

#### Supply Chain

* Pricing: added Freight Carrier Pricing and Freight Carrier Delay in pricing type selection.
* SaleOrder/Analytic : fixed the blocking of sale order when analytic template is required and there is no values
* Batch stock rules: fixed an issue where data could be skipped.

#### Intervention

* Duration: added missing intervention application type in selection.


### Developer

#### Account

DELETE FROM meta_action where name ='action-attrs-domain-onselect-journal-analytic-move-line';

---

Added AnalyticMoveLineRepository in MoveLineComputeAnalyticServiceImpl constructor. Added copyAnalyticsDataFromMoveLine method in MoveLineComputeAnalyticService.

#### Budget

DELETE FROM meta_action WHERE name = 'action-budget-budget-compute-amounts';

---

Added BudgetDistributionComputeService in PurchaseOrderLineGroupBudgetServiceImpl constructor. Added BudgetDistributionComputeService in BudgetInvoiceLineComputeServiceImpl constructor. Added BudgetDistributionComputeService in MoveLineGroupBudgetServiceImpl constructor. Added BudgetDistributionComputeService in SaleOrderLineComputeBudgetServiceImpl constructor. Change the PurchaseOrderLineService.compute to return a Map<String, Object> and not a Map<String, BigDecimal> anymore

#### Supply Chain

Added AnalyticToolSupplychainService in SaleOrderFinalizeSupplychainServiceImpl constructor. Added AnalyticToolSupplychainService in SaleOrderFinalizeBudgetServiceImpl constructor.

## [8.4.7] (2025-09-25)

### Fixes
#### Base

* User: fixed trading name not filtered on company.
* Partner: fixed error when selecting price list and the partner was not saved.
* Update Axelor Utils to 3.4.2
* API Siren: updated current version.

#### Account

* Deposit slip: fixed the date filter to use the cheque's due date rather than the deposit slip date.
* Move line: added an error message when trying to reconcile moves from incompatible accounts.
* Partner: fixed French translation for 'Unpaid invoices' and 'View all unpaid invoices'.
* Fixed asset: allow a number of depreciation of 0.
* Payment scheduler: fixed an issue where records were created without a sequence.
* Fixed asset: fixed fixed asset creation from invoice.
* ACCOUNT : Fix status mass update
* Accounting report type: fixed company sync between M2O and M2M fields.
* Payment schedule: fixed an issue where values were not reset during duplication.
* Accounting report: fixed domain filter for analytic accounts and analytic axis.
* Deposit slip: fixed display condition for deposit slip date.
* Invoice: fixed an issue where financial discount was not emptied when changing partner.

#### Bank Payment

* Bank order/UMR: fixed an issue where the user could not confirm a bank order while an active UMR is set on the partner.

#### Business Project

* Project task: fixed estimated time modification should not update the sold time.
* Project task: fixed sold time is not set when the task is linked to a task template without a product.

#### Contract

* Contract line: fixed display issue of 'Invoice from consumption' field.
* Contract line: fixed domain for product based on product per company.

#### CRM

* Lead: prevent users from reopening converted lead in kanban view.
* Event: fixed duration computation when creating a new event.

#### Production

* Production API : fixed request to fetch consumed products was not working when 'Manage consumed products on operations' is enabled.

#### Project

* Project: fixed an issue where the parent task was not assigned when clicking the create sub task button.

#### Sale

* Sale config: client box and legal note fields are now translatable.
* Sale order: fixed the sub sale order lines when merging the multiple sale orders.
* Sale order: fixed an error occurring when selecting a quantity to order on confirm wizard.

#### Supply Chain

* Sale order: fixed delivery state computation to ignore sale order lines with qty 0.
* MRP: fixed an error occurring with manufacturing order in certain cases.

#### Talent

* Sequence: added missing selection value for job position.


### Developer

#### Base

Removed 'PartnerPriceListRepository' from 'PartnerPriceListDomainServiceImpl' constructor.

---

ALTER TABLE studio_app_base DROP COLUMN IF EXISTS sirene_token_generator_url;
ALTER TABLE studio_app_base DROP COLUMN IF EXISTS sirene_secret;
ALTER TABLE studio_app_base DROP COLUMN IF EXISTS sirene_access_token;

DELETE from meta_field
WHERE name IN ('sireneTokenGeneratorUrl', 'sireneSecret', 'sireneAccessToken')
  AND meta_model = (SELECT id FROM meta_model mm WHERE mm.full_name = 'com.axelor.studio.db.AppBase');

UPDATE studio_app_base SET sirene_url = 'https://api.insee.fr/api-sirene/3.11';

#### Account

Removed action that is now useless since it will be replaced by the repository save.

DELETE FROM meta_action WHERE name = 'action-payment-schedule-payment-schedule-id';

---

For AccountingReportTypes with `typeSelect != 3000`, the company M2O field is now synced
into the company M2M field. Existing inconsistent data should be corrected using the script below. 
-- Cleanup existing M2M entries for typeSelect != 3000
DELETE FROM account_accounting_report_type_company_set
WHERE account_accounting_report_type IN (
    SELECT id FROM account_accounting_report_type
    WHERE type_select != 3000
);
-- Insert new M2M entries based on the M2O value
INSERT INTO account_accounting_report_type_company_set (account_accounting_report_type, company_set)
SELECT art.id AS account_accounting_report_type, art.company AS company_set
FROM account_accounting_report_type art
WHERE art.type_select != 3000
  AND art.company IS NOT NULL;

## [8.4.6] (2025-09-11)

### Fixes
#### Base

* Partner: fixed accounting situations when merging partners.
* Databackup: fixed a potential security breach when restoring a backup.
* Product: will now always display procurement method.

#### Account

* Account: removed export button as it has no action linked.
* Fixed asset: fixed an issue where periodicity type was not copied if fiscal plan was not selected.
* Accounting report: fixed detailed customers balance report to exclude suppliers and supplier invoices.
* Accounting report type: fixed domain filter on accounting report and correct demo data for custom type.

#### Budget

* Budget app: fixed an issue on app installation.

#### Business Project

* Business project: added a closing control on 'Finished paid' status
* ProjectTask: fixed time unit conversion issue after computing project totals.
* Business project: fixed the closing rule condition

#### Contract

* Contract: fixed an issue on contract history opening.

#### Human Resource

* Expense : disable the multi currency management until 8.5
* Lunch voucher: fixed an issue where computation did not deduct ventilated or reimbursed expenses.


### Developer

#### Business Project

Added UnitConversionForProjectService in ProjectTimeUnitServiceImpl constructor

---

Replace SaleOrderRepository by SaleOrderLineRepository in BusinessProjectClosingControlServiceImpl constructor Replace PurchaseOrderRepository by PurchaseOrderLineRepository in BusinessProjectClosingControlServiceImpl constructor Change BusinessProjectClosingControlServiceImpl.areSaleOrdersFinished to BusinessProjectClosingControlServiceImpl.areSaleOrderLinesFinished Change BusinessProjectClosingControlServiceImpl.arePurchaseOrdersInvoiced to BusinessProjectClosingControlServiceImpl.arePurchaseOrderLinesInvoiced Change BusinessProjectClosingControlServiceImpl.arePurchaseOrdersReceived to BusinessProjectClosingControlServiceImpl.arePurchaseOrderLinesReceived

#### Human Resource

If you have some expense with another currency than the company currency, you will need a script to reset it.

Script : 
UPDATE hr_expense e SET currency = c.currency
FROM base_company c WHERE c.id = e.company AND e.currency != c.currency;
DELETE FROM meta_action WHERE name = 'action-expense-attrs-kilometric-panel-visibility';

## [8.4.5] (2025-08-28)

### Fixes
#### Base

* Data backup : fixed wrong title display for integer and long fields.

#### Account

* Accounting report Analytic balance: fixed issues in Excel export.
* Move : fix technical error when accounting an empty move
* Accounting report Partner balance: fixed issues in Excel export.
* Accounting report Aged Balance: fixed issues in Excel export.
* Accounting report VAT Statement on amount received: fixed issues in Excel export.
* Accounting report Invoices which are due and unpaid: fixed issues in Excel export.
* Accounting report Payment differences: fixed issues in Excel export.
* Accounting report VAT Statement on invoices: fixed issues in Excel export.
* Accounting report Fees declaration supporting file: fixed issues in Excel export.
* Accounting report Detailed customers balance: fixed issues in Excel export.
* Accounting report General balance: fixed issues in the Excel export.
* Accounting report Analytic general ledger: fixed issues in Excel export.
* Accounting report Cash payments summary: fixed issues in Excel export.
* Accounting report Preparatory declaration DGI 2055 and Invoices with payment delay: fixed issues in Excel export.
* Accounting report : fixed domain on report type by adding company information.
* Accounting report General ledger: fixed issues in Excel export.
* AnalyticDistributionTemplate : Remove the possibility of selecting duplicate on analytic distribution template fields.
* AnalyticAccount/MoveLine/InvoiceLine: fixed wrong required condition on the analytic axis accounts in free distribution.
* Accounting report Partner general ledger: fixed issues in Excel export.
* Accounting report Preparatory Process for fees declaration: fixed issues in Excel export.
* Accounting report Custom state: fixed issues in Excel export.
* Accounting report Summary of gross values and depreciation: fixed issues in Excel export.
* Accounting report Acquisitions: fixed issues in Excel export.
* Accounting report Cheque deposit slip: fixed issues in Excel export.
* Accounting report General ledger (old presentation): fixed issues in Excel export.
* Accounting report Preparatory declaration DGI 2054: fixed issues in Excel export.
* Accounting report Journal: fixed issues in Excel export.

#### Budget

* GlobalBudget: fixed the remove of budget level when it is containing budget
* GlobalBudget/BudgetLevel/Budget : update amounts when updating budget lines values

#### CRM

* Lead: lead partner are now always prospect when converted.

#### Human Resource

* Expense: mail notification are now correctly sent when sending, validating or refusing an expense from API.

#### Production

* Manuf Order: fixed an issue that occured when manually removing a produced product with a tracking number.
* Sale order line: fixed a message notifying that no manufacturing order have been generated when all lines are blocked.
* Manufacturing order: fixed an issue where the purchase order date was not set when generated automatically during planning.
* Cost calculation: fixed an issue where the cost price was not divided by the calculation quantity when the BOM quantity was greater than 1.
* Manufacturing order: fixed an issue where an outsourced product's price from purchase order was not correctly priced in cost sheets.
* Manufacturing order: fixed an error where a LazyInitializationException occurred during partial finish.
* Cost calculation: fixed an issue where the child BOM quantity was not correctly multiplied when the BOM calculation quantity was greater than 1.

#### Purchase

* Call tender need: now set unit of the need when possible

#### Sale

* Sales order: fixed status filter on 'My Sales Orders' dashboard.
* Sale order: fixed price recomputation when editable tree is enabled.

#### Stock

* Stock move: fixed an error when clicking 'Refresh the products net mass' without saving the record.

#### Supply Chain

* PurchaseOrderLine/Analytic: fixed an issue where the analytic was required on a title line.
* Sale order: fixed wrong check on payment mode when changing partner.
* Sale order: prevent already invoiced lines to be invoiced again.
* Stock move: removed the toolbar from the 'Mass Stock Move Invoicing' wizard views.


### Developer

#### Account

DELETE FROM meta_action where name = 'action-accounting-report-record-empty-report-type';

#### Production

Method signature change: the `qtyRatio` parameter was removed from the 
`createUnitCostCalcLine` method in `UnitCostCalcLineServiceImpl`.

#### Sale

Added SubSaleOrderLineComputeService to SaleOrderCreateServiceImpl constructor.

## [8.4.4] (2025-08-14)

### Fixes
#### Base

* Partner: fixed error when merging two partners.

#### Account

* Closure assistant : fixed outrun of year computation doesn't take into account all accountTypes.
* Account management: fixed interbank code issue on 'Direct Debit' payment mode.
* Accounting report: fixed the issue related to amount in Analytic general ledger report.
* ANALYTICDISTRIBUTIONTEMPLATE : duplicated templates shouldn't be visible

#### Bank Payment

* Bank statement: fixed demo data to get dynamic dates and corrected interbank code.
* BankDetails/Umr : fixed the bank details domain on DD payment modes
* Bank statement rule: fixed partner fetch method demo data.

#### Budget

* Invoice/Move/Budget : Realized amounts needs to be computed with movelines datas
* MoveLine/Budget : fix budget distribution compute at budget change
* PurchaseOrder/Budget : fixed the use of order date to fetch the budget line associed to.

#### Business Project

* PurchaseOrder : fixed technical error when saving a project or a business project on a purchase order.

#### Human Resource

* Expense: fixed display cancel button in form view.
* Timesheet: fixed error when generating lines from planning with custom time units

#### Production

* CostSheet: fixed issue where cost related to subcontractor did not appear the in cost sheets

#### Stock

* Product: fixed unit conversion for 'Stock history' chart.

#### Supply Chain

* Sale order: fixed stock location on change of company.
* Sale order : hide delivery panel when we select a service product.

#### Intervention

* Equipment line: fixed the display of the tracking number on the form view.


### Developer

#### Account

Changed the AccountService.computeBalance method parameter. Now using a list of account types instead of an account type.

---

Added AnalyticDistributionTemplateRepository and AnalyticMoveLineService in AnalyticAttrsServiceImpl.
Added AnalyticAttrsService in MoveLineAttrsServiceImpl.
Added parameter 'moveline' in MoveLineAttrsServiceImpl.addAnalyticDistributionTemplateDomain.
Added parameter 'moveLine' in MoveLineGroupServiceImpl.getAnalyticDistributionTemplateOnSelectAttrsMap.

DELETE FROM meta_action WHERE name LIKE 'action-purchase-order-line-attrs-set-domain-analytic-distribution-template';

#### Budget

Delete updateBudgetLineAmounts and updateBudgetLineAmountWithPo from BudgetService
 Delete updateBudgetLineAmounts from BudgetLineComputeService
 Delete updateBudgetLinesFromInvoice and updateLineAmounts from BudgetInvoiceService
 Delete WorkflowCancelBudgetServiceImpl and WorkflowVentilationBudgetServiceImpl

 If you have manually changed amounts on some budget distribution on daybook moves related to invoices, you will need this script to recompute all amounts :

  UPDATE budget_budget_line bl SET realized_with_po = (SELECT COALESCE(SUM(bd.amount))
  FROM budget_budget_distribution bd
  JOIN budget_budget b ON b.id = bd.budget
  JOIN account_move_line ml ON ml.id = bd.move_line
  JOIN account_move m ON m.id = ml.move
  JOIN account_invoice i ON m.invoice = i.id
  WHERE bl.budget = b.id AND bd.move_line IS NOT NULL AND (i.purchase_order IS NOT NULL OR i.sale_order IS NOT NULL) AND bl.from_date < m.date_val AND bl.to_date >= m.date_val);
  
  UPDATE budget_budget_line bl SET realized_with_no_po = (SELECT COALESCE(SUM(bd.amount))
  FROM budget_budget_distribution bd
  JOIN budget_budget b ON b.id = bd.budget
  JOIN account_move_line ml ON ml.id = bd.move_line
  JOIN account_move m ON m.id = ml.move
  WHERE bl.budget = b.id AND bd.move_line IS NOT NULL AND bl.from_date < m.date_val AND bl.to_date >= m.date_val) - bl.realized_with_po;
  
  UPDATE budget_budget_line bl SET amount_committed = (SELECT COALESCE(SUM(bd.amount))
  FROM budget_budget_distribution bd
  JOIN budget_budget b ON b.id = bd.budget
  JOIN sale_sale_order_line sl ON sl.id = bd.sale_order_line
  JOIN sale_sale_order s ON s.id = sl.sale_order
  WHERE bl.budget = b.id AND bd.sale_order_line IS NOT NULL
  AND bl.from_date < s.order_date AND bl.to_date >= s.order_date
  AND (s.status_select = 3 OR s.status_select = 4)) - bl.realized_with_po;
  
  UPDATE budget_budget_line bl SET amount_committed = (SELECT COALESCE(SUM(bd.amount))
  FROM budget_budget_distribution bd
  JOIN budget_budget b ON b.id = bd.budget
  JOIN purchase_purchase_order_line pl ON pl.id = bd.purchase_order_line
  JOIN purchase_purchase_order p ON p.id = pl.purchase_order
  WHERE bl.budget = b.id AND bd.purchase_order_line IS NOT NULL
  AND bl.from_date < p.order_date AND bl.to_date >= p.order_date
  AND (p.status_select = 3 OR p.status_select = 4)) - bl.realized_with_po;
  
  UPDATE budget_budget_line bl SET amount_realized = realized_with_po + realized_with_no_po,
  available_amount = amount_expected - realized_with_no_po - realized_with_po,
  to_be_committed_amount = amount_expected - amount_committed;
  
  UPDATE budget_budget_line SET firm_gap = 0 WHERE available_amount > 0;
  UPDATE budget_budget_line SET firm_gap = -available_amount, available_amount = 0 WHERE available_amount < 0;
  UPDATE budget_budget_line SET to_be_committed_amount = 0 WHERE to_be_committed_amount < 0;
  
  UPDATE budget_budget b SET total_amount_committed = agg.totalAmountCommitted,
  total_amount_realized = agg.totalAmountRealized,
  available_amount = agg.availableAmount,
  realized_with_no_po = agg.realizedWithNoPo,
  realized_with_po = agg.realizedWithPo,
  total_firm_gap = agg.totalFirmGap
  FROM (SELECT bl.budget,
  SUM(bl.amount_committed) AS totalAmountCommitted,
  SUM(bl.amount_realized) AS totalAmountRealized,
  SUM(bl.available_amount) AS availableAmount,
  SUM(bl.realized_with_no_po) AS realizedWithNoPo,
  SUM(bl.realized_with_po) AS realizedWithPo,
  SUM(bl.firm_gap) AS totalFirmGap
  FROM budget_budget_line bl
  GROUP BY bl.budget
  ) agg WHERE b.id = agg.budget;
  
  UPDATE budget_budget_level bl SET total_amount_committed = agg.totalAmountCommitted,
  total_amount_realized = agg.totalAmountRealized,
  total_amount_available = agg.availableAmount,
  realized_with_no_po = agg.realizedWithNoPo,
  realized_with_po = agg.realizedWithPo,
  total_firm_gap = agg.totalFirmGap
  FROM (SELECT b.budget_level,
  COUNT(*) AS countBudget,
  SUM(b.total_amount_committed) AS totalAmountCommitted,
  SUM(b.total_amount_realized) AS totalAmountRealized,
  SUM(b.available_amount) AS availableAmount,
  SUM(b.realized_with_no_po) AS realizedWithNoPo,
  SUM(b.realized_with_po) AS realizedWithPo,
  SUM(b.total_firm_gap) AS totalFirmGap
  FROM budget_budget b
  GROUP BY b.budget_level
  ) agg WHERE bl.id = agg.budget_level AND countBudget > 0;
  
  UPDATE budget_budget_level parent SET total_amount_committed = agg.totalAmountCommitted,
  total_amount_realized = agg.totalAmountRealized,
  total_amount_available = agg.availableAmount,
  realized_with_no_po = agg.realizedWithNoPo,
  realized_with_po = agg.realizedWithPo,
  total_firm_gap = agg.totalFirmGap
  FROM (SELECT child.parent_budget_level,
  COUNT(*) AS countBudget,
  SUM(child.total_amount_committed) AS totalAmountCommitted,
  SUM(child.total_amount_realized) AS totalAmountRealized,
  SUM(child.total_amount_available) AS availableAmount,
  SUM(child.realized_with_no_po) AS realizedWithNoPo,
  SUM(child.realized_with_po) AS realizedWithPo,
  SUM(child.total_firm_gap) AS totalFirmGap
  FROM budget_budget_level child
  GROUP BY child.parent_budget_level
  ) agg WHERE parent.id = agg.parent_budget_level AND countBudget > 0;
  
  UPDATE budget_global_budget gb SET total_amount_committed = agg.totalAmountCommitted,
  total_amount_realized = agg.totalAmountRealized,
  total_amount_available = agg.availableAmount,
  realized_with_no_po = agg.realizedWithNoPo,
  realized_with_po = agg.realizedWithPo,
  total_firm_gap = agg.totalFirmGap
  FROM (SELECT b.global_budget,
  SUM(b.total_amount_committed) AS totalAmountCommitted,
  SUM(b.total_amount_realized) AS totalAmountRealized,
  SUM(b.available_amount) AS availableAmount,
  SUM(b.realized_with_no_po) AS realizedWithNoPo,
  SUM(b.realized_with_po) AS realizedWithPo,
  SUM(b.total_firm_gap) AS totalFirmGap
  FROM budget_budget b
  GROUP BY b.global_budget
  ) agg WHERE gb.id = agg.global_budget;

---

Add MoveLineToolBudgetService in MoveBudgetDistributionServiceImpl constructor.
 Add MoveLineToolBudgetService in MoveLineBudgetServiceImpl constructor
 Add a new boolean as parameter in MoveBudgetDistributionService.checkChanges

#### Human Resource

`TimesheetProjectPlanningTimeServiceImpl` now has two new constructor parameters to support `UnitConversions`.

#### Supply Chain

Added 'SaleOrderLineViewServiceSupplychain' to 'SaleOrderLineSupplychainOnLoadServiceImpl' constructor.

## [8.4.3] (2025-07-31)

### Fixes
#### Base

* Event: creating an event now automatically fill the user field.

#### Account

* PaymentSession/Refund : fixed the fact that refund were not being taken into account during the payment session
* FIXEDASSET : Issue with imported fixed assets using prorata temporis
* MoveLine: fixed invoice term due date when we update move line's due date with free payment condition.

#### Bank Payment

* Bank payment: removed some files that are not necessary anymore.
* Bank details: fixed an issue where a bank detail could not be selected with a direct debit payment mode

#### Budget

* Budget: fixed the 'Display realized with no po' button filter

#### Business Project

* App business project: updated help of options under display panel

#### Contract

* Contract: fixed NPE when creating a contract line from contract templates.
* Contract batch: fixed an issue on customer contract invoicing when grouped invoicing was false.

#### Human Resource

* Project task: reload project task view after time sheet line creation.

#### Production

* Manufacturing Order: fixed NPE of multi-level planning
* WorkCenter: removed old references of product and hrProduct

#### Project

* Project : fixed performance technical issue on project action-attrs

#### Purchase

* PurchaseOrder : Filter partner selection according to purchase order currency

#### Sale

* Sale order:  fixed the issue where partner complementary product lines were being duplicated with each new version creation.
* Sale order: fixed the default value of the printing template for sale order report wizards when generating reports.
* Sale order: refresh origin sale order when splitting lines.
* Sale order: fixed pack currency conversion.
* Sale order: sub total cost price can now be changed when not using tree grid.
* Sale order: fixed French translation on the customer deliveries button.

#### Stock

* Stock move: fixed the title of Generate invoice button.
* Tracking number: fixed the fields that were not displayed in wizard.
* Stock Move: removed 'invoiced' status on internal stock moves.
* Product: fixed 'Stock history' chart.
* Stock move: moved stock move line menu under 'Stock' menu.

#### Supply Chain

* Sale order: fixed an issue where some informations were not filled when generating a sale order from a purchase order.
* Purchase order: fixed interco configuration when merging purchase orders.
* Timetable: removed unnecessary check when changing amount.
* Product: fixed wrong calculation of available stock when the 'Manage stock reservation' configuration is enabled.
* Sale order: fixed invoiced partner and delivery partner when creating a sale order from interco, taking into account the partner relations.

#### Intervention

* Equipment: fixed the duplicated equipment display on the tree view.
* Equipment: removed the default value on 'customerWarrantyOnPartEndDate' to keep it empty on new.


### Developer

#### Account

Changed the InvoiceTermService.checkIfCustomizedInvoiceTerms parameter. Now using a list of invoice terms instead of an invoice.
New method in InvoiceTermService, called computeInvoiceTermsDueDates used to recompute the invoice terms due dates when 
changing the move line's due date on a free payment condition.
New method in InvoiceTermService, called recomputeFreeDueDates used to recompute the invoice terms due dates.

#### Business Project

Migration script
```
UPDATE meta_help SET help_value = 'By enabling this option, you will display the purchase order lines attached to a business project in the financial datas of a business project.' WHERE field_name = 'showPurchaseOrderLineRelatedToProject' and meta_help.language = 'en';
UPDATE meta_help SET help_value = 'By enabling this option, you will display the sale order lines attached to a business project in the financial datas of a business project.' WHERE field_name = 'showSaleOrderLineRelatedToProject' and meta_help.language = 'en';
UPDATE meta_help SET help_value = 'By enabling this option, you will display the production orders attached to a business project in the financial datas of a business project.' WHERE field_name = 'showProductionOrderRelatedToProject' and meta_help.language = 'en';
UPDATE meta_help SET help_value = 'By enabling this option, you will display the expenses attached to a business project in the financial datas of a business project.' WHERE field_name = 'showExpenseLineRelatedToProject' and meta_help.language = 'en';
UPDATE meta_help SET help_value = 'By enabling this option, you will display the purchase invoice lines attached to a business project in the financial datas of a business project.' WHERE field_name = 'showPurchaseInvoiceLineRelatedToProject' and meta_help.language = 'en';
UPDATE meta_help SET help_value = 'By enabling this option, you will display the sale invoice lines attached to a business project in the financial datas of a business project.' WHERE field_name = 'showSaleInvoiceLineRelatedToProject' and meta_help.language = 'en';

UPDATE meta_help SET help_value = 'En activant cette option, vous afficherez les lignes de commandes fournisseurs rattachées à une affaire dans les données financières d''une affaire.' WHERE field_name = 'showPurchaseOrderLineRelatedToProject' and meta_help.language = 'fr';
UPDATE meta_help SET help_value = 'En activant cette option, vous afficherez les lignes de commandes clients rattachées à une affaire dans les données financières d''une affaire.' WHERE field_name = 'showSaleOrderLineRelatedToProject' and meta_help.language = 'fr';
UPDATE meta_help SET help_value = 'En activant cette option, vous afficherez les ordres de production rattachés à une affaire dans les données financières d''une affaire.' WHERE field_name = 'showProductionOrderRelatedToProject' and meta_help.language = 'fr';
UPDATE meta_help SET help_value = 'En activant cette option, vous afficherez les notes de frais rattachées à une affaire dans les données financières d''une affaire.' WHERE field_name = 'showExpenseLineRelatedToProject' and meta_help.language = 'fr';
UPDATE meta_help SET help_value = 'En activant cette option, vous afficherez les lignes de factures fournisseurs rattachées à une affaire dans les données financières d''une affaire.' WHERE field_name = 'showPurchaseInvoiceLineRelatedToProject' and meta_help.language = 'fr';
UPDATE meta_help SET help_value = 'En activant cette option, vous afficherez les lignes de factures clients rattachées à une affaire dans les données financières d''une affaire.' WHERE field_name = 'showSaleInvoiceLineRelatedToProject' and meta_help.language = 'fr';
```

#### Sale

Added new PackLine parameter to SaleOrderLinePackService#fillPriceFromPackLine, SaleOrderLinePackService#getExTaxUnitPriceFromPackLine and SaleOrderLinePackService#getInTaxUnitPriceFromPackLine.
Added new Currency parameter to SaleOrderLinePackServiceImpl#getUnitPriceFromPackLine.

#### Supply Chain

Added the SaleOrderSupplychainService in the IntercoServiceImpl constructor

## [8.4.2] (2025-07-18)

### Fixes
#### Base

* Price list line: fixed the display issue with the 'Amount' title.
* Added new default theme.
* App Base: fixed French translation for some configuration settings.
* Company: Added support for dark logo
* Siren API: fixed message when having wrong credentials.
* Theme: fixed modern theme menu color.

#### Account

* INVOICE : Wrong title displayed on PDF for a credit note issued on an advance payment.
* Partner/AccountingSituation : Correct anomaly causing account fields to be empty when generating automatically a new accounting situation on the partner (when adding a new company)
* AccountingBatch/BillOfExchange : Fixed the bill of exchange data type select.
* Invoice: fixed an issue where the payment date was not emptied when duplicate or generate from a paid invoice.
* Accounting report: fixed moveStatusSelect filter display issue after a status is being selected.

#### Bank Payment

* Invoice/BillOfExchange: fixed the fact the placement move was a Sale move and not a Payment move
* Move/MassEntry : fixed error when changing partner bank details on a move line mass entry.

#### Business Project

* Sale order: removed a duplicated extension in business project module.

#### Contract

* Contract/Invoice/Credit Note : fixed the issue where the invoiced amount of the contract was positive even for credit note.

#### Human Resource

* Expense: fixed an error when emptying employee

#### Production

* Cost Calculation : Wrong calculation when Calculation quantity from the BOM is > 1
* Prod Process: fixed NPE during creation of a phases
* Sales and Operations Planning: added missing title on 'Generate MPS forecasts' wizard
* Sale order: sublines are now correctly personalized.
* Sale order: changing the bill of material and production process in a sale order line now correctly updates the sale order line details.
* MRP: fixed an issue where bill of material line marked as not stock managed where taken into account for computation.
* Prod process: Update stock locations on company change
* Bill of material: fixed the error message when updating cost price and the price was 0.
* Sale order: fixed cost price computation of operation sale order line details with a human and machine work center
* Cost calculation: prevent product creation.

#### Purchase

* Call for tender: now sorted by desc creation date
* Call for tender: fixed translations and scaling for prices and units.

#### Sale

* Sale: fixed error message when currency conversion is not found.
* Sale order: fixed read only condition for add pack button when there are no sale order lines and corrected action.
* Sale order: fixed read only condition for add line from configurator button when there are no sale order lines.

#### Stock

* Stock: fixed stock location lines by product panel in stock details by product view.
* Incoterm: set incoterm required in sale order only for company client partner.
* STOCK/LOGISTICALFORM : Fix html column headers titles on line grid

#### Supply Chain

* Sale / Purchase / Stock: fixed some views where quantity and price decimal config wasn't being used.
* Sale order: timetable amount take into account taxes or not depending on the configuration.
* SaleOrderLine : fixed technical error at the line creation
* Sale order: fixed interco configuration when merging sale orders.


### Developer

#### Base

Migration script to add theme logo mode and logo fields-

```
  ALTER TABLE base_company ADD COLUMN dark_logo BIGINT;
  ALTER TABLE base_company ADD COLUMN light_logo BIGINT;

  ALTER TABLE meta_theme ADD COLUMN logo_mode VARCHAR(255);

  CREATE INDEX base_company_dark_logo_idx ON base_company USING btree (dark_logo);
  CREATE INDEX base_company_light_logo_idx ON base_company USING btree (light_logo);

  ALTER TABLE base_company ADD CONSTRAINT fk_5mjhnp9wy6tb96qgfjlfvfp5m 
    FOREIGN KEY (dark_logo) REFERENCES meta_file(id) NOT VALID;
  ALTER TABLE base_company VALIDATE CONSTRAINT fk_5mjhnp9wy6tb96qgfjlfvfp5m;

  ALTER TABLE base_company ADD CONSTRAINT fk_fxn0yfj1un0siwp3yqo3kymbo 
    FOREIGN KEY (light_logo) REFERENCES meta_file(id) NOT VALID;
  ALTER TABLE base_company VALIDATE CONSTRAINT fk_fxn0yfj1un0siwp3yqo3kymbo;

```

#### Business Project

Removed the onLoad extension from the SaleOrder form with id `business-project-sale-order-form` as it was a duplicate.

#### Production

UnitCostCalcLineService.createUnitCostCalcLine takes qtyRatio as argument

## [8.4.1] (2025-07-03)

### Fixes
#### Base

* Data Backup: fixed translations and added help for some fields.

#### Account

* MoveLine/TaxSet: fixed technical error generating movelines without taxes in some process
* AnalyticMoveLine/MoveLine : fixed the reset of analytic accounts on moveline when changing it on analytic move line
* MassEntryMove: fixed the error message list.
* Move: improve move validation time fixing global audit tracker
* MassEntryMove: fixed the counterpart process without saving the move.

#### Human Resource

* Issue on Windows when we try to build the AOS project.

#### Production

* Sale order: display quantity and total duration for operation sale order line details.

#### Purchase

* Purchase order line: fixed an issue where quantity was not reset to valid when managing multiple quantity.
* Call for tender: added an option to activate the feature.

#### Stock

* Inventory: fixed missing parameter for inventory birt template.


### Developer

#### Base

Migration script -

```
UPDATE meta_field
SET label = 'Relative dates',
description = 'Allows exporting dates by calculating the difference with the export date. During import, the data will be updated based on the import date and the previously saved offset.'
WHERE name = 'isRelativeDate' AND meta_model IN (SELECT id FROM meta_model WHERE name = 'DataBackup');

UPDATE meta_field
SET description = 'Batch size used when reading data. Allows you to optimize performance based on database volume.'
WHERE name = 'fetchLimit' AND meta_model IN (SELECT id FROM meta_model WHERE name = 'DataBackup');

UPDATE meta_field
SET description = 'Can be used in order to keep a fixed reference to update the current existing database. Not required for loading into another database.'
WHERE name = 'updateImportId' AND meta_model IN (SELECT id FROM meta_model WHERE name = 'DataBackup');
```

#### Account

Migration script -

```
ALTER TABLE account_move ALTER COLUMN mass_entry_errors TYPE text;
```

---

MassEntryMoveCreateService.createMoveFromMassEntryList now take a move instead of the move id

#### Purchase

The following script must be played if the database is not auto updated:
```
ALTER TABLE studio_app_purchase ADD COLUMN manage_call_for_tender boolean;
```

## [8.4.0] (2025-06-26)

### Features
#### Base

* Updated Axelor Open Platform to 7.4. You can find all information on this release [here](https://github.com/axelor/axelor-open-platform/blob/7.4/CHANGELOG.md).
* Updated Axelor Studio dependency to 3.5. You can find all information on this release [here](https://github.com/axelor/axelor-studio/blob/release/3.5/CHANGELOG.md).


#### Purchase

* Added a new call for tenders feature.

#### Sale

* Sale order: allowed for partial validation of quotation line. Quotation and orders are separated if the configuration is activated.
* Sale order: managed carrier prices by freight carrier mode.

#### Account

* Partner: added different UMRs for different bank details on the same partner.
* Analytic Move line: in the move line reverse values, added a percentage on each line to be able to create multiple lines per axis.
* Fixed Asset: implemented mass disposal process.
* Invoice: managed company tax number on the invoice.

#### Production

* Sale order: added automatic creation of production order from sale order.

#### Budget

* Budget: allowed to split the amount on multiple periods.

 
[8.4.41]: https://github.com/axelor/axelor-open-suite/compare/v8.4.40...v8.4.41
[8.4.40]: https://github.com/axelor/axelor-open-suite/compare/v8.4.39...v8.4.40
[8.4.39]: https://github.com/axelor/axelor-open-suite/compare/v8.4.38...v8.4.39
[8.4.38]: https://github.com/axelor/axelor-open-suite/compare/v8.4.37...v8.4.38
[8.4.37]: https://github.com/axelor/axelor-open-suite/compare/v8.4.36...v8.4.37
[8.4.36]: https://github.com/axelor/axelor-open-suite/compare/v8.4.35...v8.4.36
[8.4.35]: https://github.com/axelor/axelor-open-suite/compare/v8.4.34...v8.4.35
[8.4.34]: https://github.com/axelor/axelor-open-suite/compare/v8.4.33...v8.4.34
[8.4.33]: https://github.com/axelor/axelor-open-suite/compare/v8.4.32...v8.4.33
[8.4.32]: https://github.com/axelor/axelor-open-suite/compare/v8.4.31...v8.4.32
[8.4.31]: https://github.com/axelor/axelor-open-suite/compare/v8.4.30...v8.4.31
[8.4.30]: https://github.com/axelor/axelor-open-suite/compare/v8.4.29...v8.4.30
[8.4.29]: https://github.com/axelor/axelor-open-suite/compare/v8.4.28...v8.4.29
[8.4.28]: https://github.com/axelor/axelor-open-suite/compare/v8.4.27...v8.4.28
[8.4.27]: https://github.com/axelor/axelor-open-suite/compare/v8.4.26...v8.4.27
[8.4.26]: https://github.com/axelor/axelor-open-suite/compare/v8.4.25...v8.4.26
[8.4.25]: https://github.com/axelor/axelor-open-suite/compare/v8.4.24...v8.4.25
[8.4.24]: https://github.com/axelor/axelor-open-suite/compare/v8.4.23...v8.4.24
[8.4.23]: https://github.com/axelor/axelor-open-suite/compare/v8.4.22...v8.4.23
[8.4.22]: https://github.com/axelor/axelor-open-suite/compare/v8.4.21...v8.4.22
[8.4.21]: https://github.com/axelor/axelor-open-suite/compare/v8.4.20...v8.4.21
[8.4.20]: https://github.com/axelor/axelor-open-suite/compare/v8.4.19...v8.4.20
[8.4.19]: https://github.com/axelor/axelor-open-suite/compare/v8.4.18...v8.4.19
[8.4.18]: https://github.com/axelor/axelor-open-suite/compare/v8.4.17...v8.4.18
[8.4.17]: https://github.com/axelor/axelor-open-suite/compare/v8.4.16...v8.4.17
[8.4.16]: https://github.com/axelor/axelor-open-suite/compare/v8.4.15...v8.4.16
[8.4.15]: https://github.com/axelor/axelor-open-suite/compare/v8.4.14...v8.4.15
[8.4.14]: https://github.com/axelor/axelor-open-suite/compare/v8.4.13...v8.4.14
[8.4.13]: https://github.com/axelor/axelor-open-suite/compare/v8.4.12...v8.4.13
[8.4.12]: https://github.com/axelor/axelor-open-suite/compare/v8.4.11...v8.4.12
[8.4.11]: https://github.com/axelor/axelor-open-suite/compare/v8.4.10...v8.4.11
[8.4.10]: https://github.com/axelor/axelor-open-suite/compare/v8.4.9...v8.4.10
[8.4.9]: https://github.com/axelor/axelor-open-suite/compare/v8.4.8...v8.4.9
[8.4.8]: https://github.com/axelor/axelor-open-suite/compare/v8.4.7...v8.4.8
[8.4.7]: https://github.com/axelor/axelor-open-suite/compare/v8.4.6...v8.4.7
[8.4.6]: https://github.com/axelor/axelor-open-suite/compare/v8.4.5...v8.4.6
[8.4.5]: https://github.com/axelor/axelor-open-suite/compare/v8.4.4...v8.4.5
[8.4.4]: https://github.com/axelor/axelor-open-suite/compare/v8.4.3...v8.4.4
[8.4.3]: https://github.com/axelor/axelor-open-suite/compare/v8.4.2...v8.4.3
[8.4.2]: https://github.com/axelor/axelor-open-suite/compare/v8.4.1...v8.4.2
[8.4.1]: https://github.com/axelor/axelor-open-suite/compare/v8.4.0...v8.4.1
[8.4.0]: https://github.com/axelor/axelor-open-suite/compare/v8.3.9...v8.4.0
