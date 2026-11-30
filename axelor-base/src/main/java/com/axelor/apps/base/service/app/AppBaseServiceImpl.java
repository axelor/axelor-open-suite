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
package com.axelor.apps.base.service.app;

import com.axelor.app.AppSettings;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.AddressTemplate;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.CurrencyConversionLine;
import com.axelor.apps.base.db.Localization;
import com.axelor.apps.base.db.Unit;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.exceptions.BaseExceptionMessage;
import com.axelor.auth.AuthUtils;
import com.axelor.auth.db.User;
import com.axelor.cache.AxelorCache;
import com.axelor.cache.CacheBuilder;
import com.axelor.common.StringUtils;
import com.axelor.db.JPA;
import com.axelor.db.Query;
import com.axelor.i18n.I18n;
import com.axelor.meta.MetaFiles;
import com.axelor.meta.db.MetaField;
import com.axelor.studio.app.service.AppService;
import com.axelor.studio.app.service.ScriptAppServiceImpl;
import com.axelor.studio.db.AppBase;
import com.google.common.base.Strings;
import com.google.inject.persist.Transactional;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.persistence.FlushModeType;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Singleton
public class AppBaseServiceImpl extends ScriptAppServiceImpl implements AppBaseService {

  protected static String DEFAULT_LOCALE = "en_GB";

  protected static final String APP_ACTIVE_QUERY =
      "select self.active from App self where self.code = :code";

  /**
   * Active flag of the apps, keyed by app code and, when multi tenancy is enabled, isolated per
   * tenant. Cleared by {@link com.axelor.apps.base.db.repo.AppListener} once an app is saved or
   * removed, the expiration only bounding how long a value installed on another node of a cluster
   * can stay stale.
   */
  protected static final AxelorCache<String, Boolean> appActiveCache =
      CacheBuilder.newBuilder("appActiveCache")
          .maximumSize(200)
          .expireAfterWrite(Duration.ofMinutes(1))
          .build();

  @Inject
  public AppBaseServiceImpl(AppService appService) {
    super(appService);
  }

  @Override
  public AppBase getAppBase() {
    return Query.of(AppBase.class).cacheable().autoFlush(false).fetchOne();
  }

  /**
   * Whether the app with the given code is installed and active.
   *
   * <p>This check runs on every cross-module service override, so the flag is served from {@link
   * #appActiveCache} instead of loading the app record: the value is read once per app code, then
   * kept in memory until the app is saved or removed.
   *
   * <p>As the flag is loaded without flushing the persistence context, an app installed in the
   * current transaction is only seen once that transaction is committed.
   *
   * @param code the app code, as stored on the app record
   * @return true when the app exists and is active, false otherwise
   */
  @Override
  public boolean isApp(String code) {
    if (code == null) {
      return false;
    }

    return Boolean.TRUE.equals(appActiveCache.get(code, AppBaseServiceImpl::fetchAppActive));
  }

  /** Drops the cached flags of the current tenant, so the next check reloads them. */
  public static void invalidateAppActiveCache() {
    appActiveCache.invalidateAll();
  }

  /**
   * Reads the active flag from the database, without hydrating the app entity and without flushing
   * the persistence context.
   */
  protected static Boolean fetchAppActive(String code) {
    List<Boolean> results =
        JPA.em()
            .createQuery(APP_ACTIVE_QUERY, Boolean.class)
            .setParameter("code", code)
            .setFlushMode(FlushModeType.COMMIT)
            .setMaxResults(1)
            .getResultList();

    return !results.isEmpty() && Boolean.TRUE.equals(results.get(0));
  }

  @Override
  public ZonedDateTime getTodayDateTime() {
    return getTodayDateTime(null);
  }

  public ZonedDateTime getTodayDateTime(Company company) {

    ZoneId targetZone =
        (company != null && StringUtils.notBlank(company.getTimezone()))
            ? ZoneId.of(company.getTimezone())
            : ZoneId.systemDefault();
    ZonedDateTime todayDateTime = ZonedDateTime.now(targetZone);

    String applicationMode = AppSettings.get().get("application.mode", "prod");

    if ("dev".equals(applicationMode)) {
      User user = AuthUtils.getUser();
      if (user != null && user.getTodayDateT() != null) {
        todayDateTime = user.getTodayDateT().withZoneSameInstant(targetZone);
      } else {
        AppBase appBase = getAppBase();
        if (appBase != null && appBase.getTodayDateT() != null) {
          return appBase.getTodayDateT().withZoneSameInstant(targetZone);
        }
      }
    }

    return todayDateTime;
  }

  @Override
  public LocalDate getTodayDate(Company company) {

    return getTodayDateTime(company).toLocalDate();
  }

  @Override
  public int getNbDecimalDigitForUnitPrice() {

    AppBase appBase = getAppBase();

    if (appBase != null) {
      return appBase.getNbDecimalDigitForUnitPrice();
    }

    return DEFAULT_NB_DECIMAL_DIGITS;
  }

  @Override
  public int getGlobalTrackingLogPersistence() {
    AppBase appBase = getAppBase();
    if (appBase != null) {
      return appBase.getGlobalTrackingLogPersistence();
    }
    return DEFAULT_TRACKING_MONTHS_PERSISTENCE;
  }

  @Override
  public int getNbDecimalDigitForQty() {

    AppBase appBase = getAppBase();

    if (appBase != null) {
      return appBase.getNbDecimalDigitForQty();
    }

    return DEFAULT_NB_DECIMAL_DIGITS;
  }

  @Override
  public int getNbDecimalDigitForTaxRate() {
    // Called from the computed name and full name of TaxLine, which Hibernate evaluates while
    // persisting and flushing: read only this value, without loading AppBase and without flush.
    List<Map> result =
        Query.of(AppBase.class)
            .cacheable()
            .autoFlush(false)
            .select("nbDecimalDigitForTaxRate")
            .fetch(1, 0);

    if (result.isEmpty()) {
      return DEFAULT_NB_DECIMAL_DIGITS;
    }

    Integer nbDecimalDigitForTaxRate = (Integer) result.get(0).get("nbDecimalDigitForTaxRate");

    return nbDecimalDigitForTaxRate != null ? nbDecimalDigitForTaxRate : DEFAULT_NB_DECIMAL_DIGITS;
  }

  @Override
  public String getDefaultPartnerLocale() {

    AppBase appBase = getAppBase();

    if (appBase != null) {
      Localization localization = appBase.getDefaultPartnerLocalization();
      if (localization != null && !Strings.isNullOrEmpty(localization.getCode())) {
        return localization.getCode();
      }
    }
    return DEFAULT_LOCALE;
  }

  @Override
  public AddressTemplate getDefaultAddressTemplate() throws AxelorException {
    AppBase appBase = getAppBase();

    if (appBase != null) {
      AddressTemplate addressTemplate = appBase.getDefaultAddressTemplate();
      if (addressTemplate != null) {
        return addressTemplate;
      }
    }
    throw new AxelorException(
        appBase,
        TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
        I18n.get(BaseExceptionMessage.NO_DEFAULT_ADDRESS_TEMPLATE));
  }

  // Conversion de devise

  /**
   * Obtenir la tva à 0%
   *
   * @return
   */
  @Override
  public List<CurrencyConversionLine> getCurrencyConfigurationLineList() {
    AppBase appBase = getAppBase();
    if (appBase != null) {
      return appBase.getCurrencyConversionLineList();
    } else {
      return null;
    }
  }

  @Override
  public BigDecimal getDurationHours(BigDecimal duration) {

    if (duration == null) {
      return null;
    }

    AppBase appBase = this.getAppBase();

    if (appBase != null) {
      String timePref = appBase.getTimeLoggingPreferenceSelect();

      if (timePref.equals("days")) {
        duration = duration.multiply(appBase.getDailyWorkHours());
      } else if (timePref.equals("minutes")) {
        duration = duration.divide(new BigDecimal(60), 2, RoundingMode.HALF_UP);
      }
    }

    return duration;
  }

  @Override
  public BigDecimal getGeneralDuration(BigDecimal duration) {

    if (duration == null) {
      return null;
    }

    AppBase appBase = getAppBase();

    if (appBase != null) {
      String timePref = appBase.getTimeLoggingPreferenceSelect();

      BigDecimal dailyWorkHrs = appBase.getDailyWorkHours();

      if (timePref.equals("days")
          && dailyWorkHrs != null
          && dailyWorkHrs.compareTo(BigDecimal.ZERO) != 0) {
        duration = duration.divide(dailyWorkHrs, 2, RoundingMode.HALF_UP);
      } else if (timePref.equals("minutes")) {
        duration = duration.multiply(new BigDecimal(60));
      }
    }

    return duration;
  }

  @Override
  public Unit getUnitDays() throws AxelorException {
    AppBase appBase = getAppBase();
    Unit daysUnit = appBase.getUnitDays();
    if (daysUnit == null) {
      throw new AxelorException(
          appBase,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(BaseExceptionMessage.APP_BASE_NO_UNIT_DAYS));
    }
    return daysUnit;
  }

  @Override
  public Unit getUnitHours() throws AxelorException {
    AppBase appBase = getAppBase();
    Unit hoursUnit = appBase.getUnitHours();
    if (hoursUnit == null) {
      throw new AxelorException(
          appBase,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(BaseExceptionMessage.APP_BASE_NO_UNIT_HOURS));
    }
    return hoursUnit;
  }

  @Override
  public Unit getUnitMinutes() throws AxelorException {
    AppBase appBase = getAppBase();
    Unit minuteUnit = appBase.getUnitMinutes();
    if (minuteUnit == null) {
      throw new AxelorException(
          appBase,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(BaseExceptionMessage.APP_BASE_NO_UNIT_MINUTES));
    }
    return minuteUnit;
  }

  @Override
  public BigDecimal getDailyWorkHours() throws AxelorException {
    AppBase appBase = getAppBase();
    BigDecimal dailyWorkHours = appBase.getDailyWorkHours();
    if (dailyWorkHours == null || dailyWorkHours.signum() <= 0) {
      throw new AxelorException(
          appBase,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(BaseExceptionMessage.APP_BASE_NO_UNIT_DAILY_WORK_HOURS));
    }
    return dailyWorkHours;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional
  public void setManageMultiBanks(boolean manageMultiBanks) {
    getAppBase().setManageMultiBanks(manageMultiBanks);
  }

  @Override
  public int getProcessTimeout() {
    int processTimeout = getAppBase().getProcessTimeout();
    if (processTimeout < 1) {
      return 10;
    } else {
      return processTimeout;
    }
  }

  @Override
  public String getSireneUrl() throws AxelorException {
    AppBase appBase = getAppBase();
    String sireneUrl = appBase.getSireneUrl();
    if (sireneUrl != null) {
      return sireneUrl;
    } else {
      throw new AxelorException(
          appBase,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(BaseExceptionMessage.APP_BASE_SIRENE_API_URL_MISSING));
    }
  }

  @Override
  public String getImportErrorPath() throws IOException {
    AppBase appBase = getAppBase();
    String dir =
        String.format(
            "import_error_%s", getTodayDateTime().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    if (appBase != null && StringUtils.notEmpty(appBase.getImportErrorPath())) {
      return appBase.getImportErrorPath() + File.separator + dir;
    }
    return createTempDir(dir).toFile().getPath();
  }

  @Override
  public Set<MetaField> getEnabledCompanySpecificProductFields() {
    AppBase appBase = getAppBase();
    if (!appBase.getShowProductCompanies()
        || appBase.getCompanySpecificProductFieldsSet() == null) {
      return Collections.emptySet();
    }
    return appBase.getCompanySpecificProductFieldsSet();
  }

  protected Path createTempDir(String dir) throws IOException {
    Path tmp = MetaFiles.getPath("tmp");
    return Files.createDirectories(tmp.resolve(dir));
  }
}
