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
package com.axelor.apps.base.service;

import static com.axelor.apps.base.db.repo.PartnerRepository.PARTNER_TYPE_INDIVIDUAL;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Address;
import com.axelor.apps.base.db.BankDetails;
import com.axelor.apps.base.db.Company;
import com.axelor.apps.base.db.Currency;
import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.db.PartnerAddress;
import com.axelor.apps.base.db.PartnerContactLink;
import com.axelor.apps.base.db.PartnerPriceList;
import com.axelor.apps.base.db.PriceList;
import com.axelor.apps.base.db.repo.PartnerAddressRepository;
import com.axelor.apps.base.db.repo.PartnerRepository;
import com.axelor.apps.base.db.repo.SequenceRepository;
import com.axelor.apps.base.db.repo.TraceBackRepository;
import com.axelor.apps.base.exceptions.BaseExceptionMessage;
import com.axelor.apps.base.service.administration.SequenceService;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.partner.PartnerContactLinkService;
import com.axelor.apps.base.service.partner.registrationnumber.RegistrationCodeHelper;
import com.axelor.auth.AuthUtils;
import com.axelor.auth.db.User;
import com.axelor.common.ObjectUtils;
import com.axelor.common.StringUtils;
import com.axelor.db.JPA;
import com.axelor.db.Query;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.axelor.message.db.EmailAddress;
import com.axelor.utils.helpers.ComputeNameHelper;
import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.google.inject.persist.Transactional;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import java.lang.invoke.MethodHandles;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Singleton
public class PartnerServiceImpl implements PartnerService {

  private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
  public static final int MAX_LEVEL_OF_PARTNER = 20;

  protected PartnerRepository partnerRepo;
  protected AppBaseService appBaseService;

  protected PartnerContactLinkService partnerContactLinkService;

  @Inject
  public PartnerServiceImpl(
      PartnerRepository partnerRepo,
      AppBaseService appBaseService,
      PartnerContactLinkService partnerContactLinkService) {
    this.partnerRepo = partnerRepo;
    this.appBaseService = appBaseService;
    this.partnerContactLinkService = partnerContactLinkService;
  }

  private Pattern phoneNumberPattern =
      Pattern.compile("^\\+?(?:[0-9]{2,3}(?:\\s|\\.)?){3,6}[0-9]{2,3}$");

  public Partner createPartner(
      String name,
      String firstName,
      String fixedPhone,
      String mobilePhone,
      EmailAddress emailAddress,
      Currency currency,
      Address deliveryAddress,
      Address mainInvoicingAddress,
      boolean createContact) {
    Partner partner = new Partner();

    partner.setName(name);
    partner.setFirstName(firstName);
    partner.setPartnerTypeSelect(PartnerRepository.PARTNER_TYPE_COMPANY);
    partner.setIsProspect(true);
    partner.setFixedPhone(fixedPhone);
    partner.setMobilePhone(mobilePhone);
    partner.setEmailAddress(emailAddress);
    partner.setCurrency(currency);
    this.setPartnerFullName(partner);

    if (createContact) {
      Partner contact =
          this.createContact(
              partner,
              name,
              firstName,
              fixedPhone,
              mobilePhone,
              emailAddress != null ? new EmailAddress(emailAddress.getAddress()) : null,
              mainInvoicingAddress);
      partner.addContactPartnerSetItem(contact);
    }

    if (deliveryAddress == mainInvoicingAddress) {
      addPartnerAddress(partner, mainInvoicingAddress, true, true, true);
    } else {
      addPartnerAddress(partner, deliveryAddress, true, false, true);
      addPartnerAddress(partner, mainInvoicingAddress, true, true, false);
    }

    return partner;
  }

  public Partner createContact(
      Partner partner,
      String name,
      String firstName,
      String fixedPhone,
      String mobilePhone,
      EmailAddress emailAddress,
      Address mainAddress) {

    Partner contact = new Partner();
    contact.setPartnerTypeSelect(PARTNER_TYPE_INDIVIDUAL);
    contact.setIsContact(true);
    contact.setName(name);
    contact.setFirstName(firstName);
    contact.setMainPartner(partner);
    contact.setEmailAddress(emailAddress);
    contact.setMainAddress(mainAddress);
    this.setPartnerFullName(contact);

    return partner;
  }

  @Override
  public void onSave(Partner partner) throws AxelorException {

    checkDuplicateContactNames(partner);

    if (partner.getPartnerSeq() == null
        && appBaseService.getAppBase().getGeneratePartnerSequence()) {
      String seq =
          Beans.get(SequenceService.class)
              .getSequenceNumber(SequenceRepository.PARTNER, Partner.class, "partnerSeq", partner);
      if (seq == null) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
            I18n.get(BaseExceptionMessage.PARTNER_1));
      }
      partner.setPartnerSeq(seq);
    }

    partnerContactLinkService.onContactSave(partner);

    if (partner.getEmailAddress() != null) {
      long existEmailCount =
          partnerRepo
              .all()
              .filter(
                  "self.id != ?1 and self.emailAddress = ?2",
                  partner.getId(),
                  partner.getEmailAddress())
              .count();

      if (existEmailCount > 0) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_NO_UNIQUE_KEY,
            I18n.get(BaseExceptionMessage.PARTNER_EMAIL_EXIST));
      }
    }

    updatePartnerAddress(partner);

    if (partner.getPartnerTypeSelect() == PARTNER_TYPE_INDIVIDUAL) {
      partner.setContactPartnerSet(new HashSet<>());
    }

    this.setPartnerFullName(partner);
  }

  protected void checkDuplicateContactNames(Partner partner) throws AxelorException {
    Partner duplicate = findDuplicateContact(partner);
    if (duplicate != null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_INCONSISTENCY,
          I18n.get(BaseExceptionMessage.PARTNER_CONTACT_PROBABLE_DUPLICATE),
          duplicate.getSimpleFullName(),
          getContactCompanyName(duplicate));
    }
    if (partner.getIsContact() || ObjectUtils.isEmpty(partner.getContactPartnerSet())) {
      return;
    }

    Map<String, List<Partner>> contactsByName = new HashMap<>();
    for (Partner contact : partner.getContactPartnerSet()) {
      Partner duplicateContact = findDuplicateContact(contact);
      String contactName = computeSimpleFullName(contact);
      if (duplicateContact == null && !Strings.isNullOrEmpty(contactName)) {
        List<Partner> homonyms =
            contactsByName.computeIfAbsent(
                contactName.toLowerCase(Locale.ROOT), name -> new ArrayList<>());
        duplicateContact =
            homonyms.stream()
                .filter(
                    homonym ->
                        isSameContactDetails(contact, homonym)
                            && !isExistingProbableDuplicate(contact, homonym))
                .findFirst()
                .orElse(null);
        homonyms.add(contact);
      }
      if (duplicateContact != null) {
        throw new AxelorException(
            TraceBackRepository.CATEGORY_INCONSISTENCY,
            I18n.get(BaseExceptionMessage.PARTNER_CONTACT_PROBABLE_DUPLICATE_IN_COMPANY),
            contactName,
            computeSimpleFullName(duplicateContact),
            getContactCompanyName(duplicateContact));
      }
    }
  }

  protected Partner findDuplicateContact(Partner partner) {
    if (!partner.getIsContact()
        || (getContactEmails(partner).isEmpty() && getContactPhones(partner).isEmpty())) {
      return null;
    }
    Query<Partner> homonymQuery = getDuplicatePartnerQuery(partner, false, true);
    if (homonymQuery == null) {
      return null;
    }
    return homonymQuery.fetch().stream()
        .filter(
            homonym ->
                isSameContactDetails(partner, homonym)
                    && !isExistingProbableDuplicate(partner, homonym))
        .findFirst()
        .orElse(null);
  }

  protected boolean isExistingProbableDuplicate(Partner contact, Partner otherContact) {
    if (contact.getId() == null || otherContact.getId() == null) {
      return false;
    }
    try (EntityManager committedEm = JPA.em().getEntityManagerFactory().createEntityManager()) {
      Partner committedContact = committedEm.find(Partner.class, contact.getId());
      Partner committedOtherContact = committedEm.find(Partner.class, otherContact.getId());
      return committedContact != null
          && committedOtherContact != null
          && Strings.nullToEmpty(computeSimpleFullName(committedContact))
              .equalsIgnoreCase(Strings.nullToEmpty(computeSimpleFullName(committedOtherContact)))
          && isSameContactDetails(committedContact, committedOtherContact);
    }
  }

  protected boolean isSameContactDetails(Partner contact, Partner otherContact) {
    Set<String> otherEmails = getContactEmails(otherContact);
    Set<String> otherPhones = getContactPhones(otherContact);
    return getContactEmails(contact).stream().anyMatch(otherEmails::contains)
        || getContactPhones(contact).stream().anyMatch(otherPhones::contains);
  }

  protected Set<String> getContactEmails(Partner contact) {
    List<EmailAddress> emailAddressList = new ArrayList<>();
    emailAddressList.add(contact.getEmailAddress());
    if (contact.getPartnerContactLinkList() != null) {
      contact.getPartnerContactLinkList().stream()
          .map(PartnerContactLink::getEmailAddress)
          .forEach(emailAddressList::add);
    }
    return emailAddressList.stream()
        .filter(emailAddress -> emailAddress != null)
        .map(EmailAddress::getAddress)
        .filter(StringUtils::notBlank)
        .map(address -> address.trim().toLowerCase(Locale.ROOT))
        .collect(Collectors.toSet());
  }

  protected Set<String> getContactPhones(Partner contact) {
    List<String> phoneList = new ArrayList<>();
    phoneList.add(contact.getFixedPhone());
    phoneList.add(contact.getMobilePhone());
    if (contact.getPartnerContactLinkList() != null) {
      contact.getPartnerContactLinkList().stream()
          .map(PartnerContactLink::getFixedPhone)
          .forEach(phoneList::add);
    }
    return phoneList.stream()
        .filter(StringUtils::notBlank)
        .map(phone -> phone.replaceAll("\\D", ""))
        .filter(StringUtils::notBlank)
        .collect(Collectors.toSet());
  }

  @Override
  public String checkIfHomonymContactExists(Partner partner) {
    if (!partner.getIsContact()
        || !isContactNameChanged(partner)
        || findDuplicateContact(partner) != null) {
      return "";
    }
    Partner homonym = isThereDuplicatePartnerQuery(partner, false, true);
    if (homonym == null) {
      return "";
    }
    return String.format(
        I18n.get(BaseExceptionMessage.PARTNER_CONTACT_HOMONYM_EXIST),
        homonym.getSimpleFullName(),
        getContactCompanyName(homonym));
  }

  protected boolean isContactNameChanged(Partner partner) {
    if (partner.getId() == null) {
      return true;
    }
    Partner savedPartner = partnerRepo.find(partner.getId());
    return savedPartner == null
        || !Strings.nullToEmpty(computeSimpleFullName(partner))
            .equalsIgnoreCase(Strings.nullToEmpty(computeSimpleFullName(savedPartner)));
  }

  protected String getContactCompanyName(Partner contact) {
    return contact.getMainPartner() != null
        ? contact.getMainPartner().getSimpleFullName()
        : I18n.get(BaseExceptionMessage.PARTNER_CONTACT_WITHOUT_COMPANY);
  }

  /**
   * Updates M2O and O2M fields of partner that manage partner addresses. This method ensures
   * consistency between these two fields.
   *
   * @param partner
   * @throws AxelorException
   */
  @Override
  public void updatePartnerAddress(Partner partner) throws AxelorException {
    Address address = partner.getMainAddress();

    if (!partner.getIsContact() && !partner.getIsEmployee()) {
      if (partner.getPartnerAddressList() != null) {
        partner.setMainAddress(checkDefaultAddress(partner));
      }
    } else if (address == null) {
      partner.removePartnerAddressListItem(
          JPA.all(PartnerAddress.class)
              .filter("self.partner.id = :partnerId AND self.isDefaultAddr = true")
              .bind("partnerId", partner.getId())
              .fetchOne());

    } else if (partner.getPartnerAddressList() != null
        && partner.getPartnerAddressList().stream()
            .map(PartnerAddress::getAddress)
            .noneMatch(address::equals)) {
      PartnerAddress mainAddress = new PartnerAddress();
      mainAddress.setAddress(address);
      mainAddress.setIsDefaultAddr(true);
      mainAddress.setIsDeliveryAddr(true);
      mainAddress.setIsInvoicingAddr(true);
      partner.addPartnerAddressListItem(mainAddress);
    }
  }

  /**
   * Ensures that there is exactly one default invoicing address and no more than one default
   * delivery address. If the partner address list is valid, returns the default invoicing address.
   *
   * @param partner
   * @throws AxelorException
   */
  protected Address checkDefaultAddress(Partner partner) throws AxelorException {
    List<PartnerAddress> partnerAddressList = partner.getPartnerAddressList();
    Address defaultInvoicingAddress = null;
    Address defaultDeliveryAddress = null;

    if (partnerAddressList != null) {
      for (PartnerAddress partnerAddress : partnerAddressList) {
        if (partnerAddress.getIsDefaultAddr() && partnerAddress.getIsInvoicingAddr()) {
          if (defaultInvoicingAddress != null) {
            throw new AxelorException(
                TraceBackRepository.CATEGORY_INCONSISTENCY,
                I18n.get(BaseExceptionMessage.ADDRESS_8));
          }
          defaultInvoicingAddress = partnerAddress.getAddress();
        }

        if (partnerAddress.getIsDefaultAddr() && partnerAddress.getIsDeliveryAddr()) {
          if (defaultDeliveryAddress != null) {
            throw new AxelorException(
                TraceBackRepository.CATEGORY_INCONSISTENCY,
                I18n.get(BaseExceptionMessage.ADDRESS_9));
          }
          defaultDeliveryAddress = partnerAddress.getAddress();
        }
      }
    }
    return defaultInvoicingAddress;
  }

  @Override
  public void setPartnerFullName(Partner partner) {
    partner.setSimpleFullName(this.computeSimpleFullName(partner));
    partner.setFullName(this.computeFullName(partner));
  }

  @Override
  public String computeFullName(Partner partner) {
    return ComputeNameHelper.computeFullName(
        partner.getFirstName(),
        partner.getName(),
        partner.getPartnerSeq(),
        String.valueOf(partner.getId()));
  }

  @Override
  public String computeSimpleFullName(Partner partner) {
    return ComputeNameHelper.computeSimpleFullName(
        partner.getFirstName(), partner.getName(), String.valueOf(partner.getId()));
  }

  @Override
  public Map<String, String> getSocialNetworkUrl(
      String name, String firstName, Integer typeSelect) {

    Map<String, String> urlMap = new HashMap<String, String>();
    if (typeSelect == 2) {
      name =
          firstName != null && name != null
              ? firstName + "+" + name
              : name == null ? firstName : name;
    }
    name = name == null ? "" : name;
    urlMap.put(
        "google",
        "<a href='https://www.google.com/search?q="
            + name
            + "&gws_rd=cr"
            + "' target='_blank' >"
            + "<img src='img/social/google.svg'/>"
            + "</a>");
    urlMap.put(
        "linkedin",
        "<a href='https://www.linkedin.com/company/"
            + name
            + "' target='_blank' >"
            + "<img src='img/social/linkedin.svg'/>"
            + "</a>");
    if (typeSelect == 2) {
      urlMap.put(
          "linkedin",
          "<a href='http://www.linkedin.com/pub/dir/"
              + name.replace("+", "/")
              + "' target='_blank' >"
              + "<img src='img/social/linkedin.svg'/>"
              + "</a>");
    }

    return urlMap;
  }

  @Deprecated
  @Override
  public List<Long> findPartnerMails(Partner partner, int emailType) {
    List<Long> idList = new ArrayList<Long>();

    idList.addAll(this.findMailsFromPartner(partner, emailType));

    if (partner.getIsContact()) {
      return idList;
    }

    Set<Partner> contactSet = partner.getContactPartnerSet();
    if (contactSet != null && !contactSet.isEmpty()) {
      for (Partner contact : contactSet) {
        idList.addAll(this.findMailsFromPartner(contact, emailType));
      }
    }
    return idList;
  }

  @Override
  public List<Long> findMailsFromPartner(Partner partner, int emailType) {
    return Beans.get(PartnerMailQueryService.class).findMailsFromPartner(partner, emailType);
  }

  protected PartnerAddress createPartnerAddress(Address address, Boolean isDefault) {

    PartnerAddress partnerAddress = new PartnerAddress();
    partnerAddress.setAddress(address);
    partnerAddress.setIsDefaultAddr(isDefault);

    return partnerAddress;
  }

  @Transactional
  @Override
  public void resetDefaultAddress(Partner partner, String addrTypeQuery) {

    if (partner.getId() != null) {
      PartnerAddressRepository partnerAddressRepo = Beans.get(PartnerAddressRepository.class);
      PartnerAddress partnerAddress =
          partnerAddressRepo
              .all()
              .filter(
                  "self.partner.id = ? AND self.isDefaultAddr = true" + addrTypeQuery,
                  partner.getId())
              .fetchOne();
      if (partnerAddress != null) {
        partnerAddress.setIsDefaultAddr(false);
        partnerAddressRepo.save(partnerAddress);
      }
    }
  }

  @Override
  public Partner addPartnerAddress(
      Partner partner,
      Address address,
      Boolean isDefault,
      Boolean isInvoicing,
      Boolean isDelivery) {

    PartnerAddress partnerAddress = createPartnerAddress(address, isDefault);

    if (isDefault != null && isDefault) {
      LOG.debug("Add partner address : isDelivery = {}", isDelivery);
      LOG.debug("Add partner address : isInvoicing = {}", isInvoicing);

      String query =
          String.format(
              " AND self.isDeliveryAddr = %s AND self.isInvoicingAddr = %s",
              isDelivery, isInvoicing);
      resetDefaultAddress(partner, query);
    }

    partnerAddress.setIsInvoicingAddr(isInvoicing);
    partnerAddress.setIsDeliveryAddr(isDelivery);
    partnerAddress.setIsDefaultAddr(isDefault);
    partner.addPartnerAddressListItem(partnerAddress);

    return partner;
  }

  @Override
  public void addContactToPartner(Partner contact) {
    if (contact.getMainPartner() != null) {
      Partner partner = contact.getMainPartner();

      partner.addContactPartnerSetItem(contact);
      savePartner(partner);
    }
  }

  protected Address getAddress(Partner partner, String querySpecific, String queryComman) {

    if (partner != null) {
      PartnerAddressRepository partnerAddressRepo = Beans.get(PartnerAddressRepository.class);

      List<PartnerAddress> partnerAddressList =
          partnerAddressRepo.all().filter(querySpecific, partner.getId()).fetch();
      if (partnerAddressList.isEmpty()) {
        partnerAddressList = partnerAddressRepo.all().filter(queryComman, partner.getId()).fetch();

        if (partnerAddressList.isEmpty()) {
          partnerAddressList =
              partnerAddressRepo.all().filter("self.partner.id = ?1", partner.getId()).fetch();
        }
      }

      if (partnerAddressList.size() == 1) {
        return partnerAddressList.get(0).getAddress();
      }
      for (PartnerAddress partnerAddress : partnerAddressList) {
        if (partnerAddress.getIsDefaultAddr()) {
          return partnerAddress.getAddress();
        }
      }
    }

    return null;
  }

  @Override
  public Address getInvoicingAddress(Partner partner) {

    return getAddress(
        partner,
        "self.partner.id = ?1 AND self.isInvoicingAddr = true AND self.isDeliveryAddr = false AND self.isDefaultAddr = true",
        "self.partner.id = ?1 AND self.isInvoicingAddr = true");
  }

  @Override
  public Address getDeliveryAddress(Partner partner) {

    return getAddress(
        partner,
        "self.partner.id = ?1 AND self.isDeliveryAddr = true AND self.isInvoicingAddr = false AND self.isDefaultAddr = true",
        "self.partner.id = ?1 AND self.isDeliveryAddr = true");
  }

  @Override
  public Address getDefaultAddress(Partner partner) {

    return getAddress(
        partner,
        "self.partner.id = ?1 AND self.isDeliveryAddr = true AND self.isInvoicingAddr = true AND self.isDefaultAddr = true",
        "self.partner.id = ?1 AND self.isDefaultAddr = true");
  }

  @Transactional
  @Override
  public Partner savePartner(Partner partner) {
    return partnerRepo.save(partner);
  }

  @Override
  public BankDetails getDefaultBankDetails(Partner partner) {
    return partner.getBankDetailsList().stream()
        .filter(BankDetails::getIsDefault)
        .findFirst()
        .orElse(null);
  }

  @Transactional(rollbackOn = {Exception.class})
  @Override
  public String getSIRENNumber(Partner partner) throws AxelorException {
    char[] Str = new char[9];
    if (partner == null) {
      throw new AxelorException(
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(BaseExceptionMessage.PARTNER_2),
          I18n.get(BaseExceptionMessage.EXCEPTION),
          "");
    }
    if (partner.getRegistrationCode() == null || partner.getRegistrationCode().isEmpty()) {
      throw new AxelorException(
          partner,
          TraceBackRepository.CATEGORY_CONFIGURATION_ERROR,
          I18n.get(BaseExceptionMessage.PARTNER_2),
          I18n.get(BaseExceptionMessage.EXCEPTION),
          partner.getName());
    } else {
      String registrationCode = partner.getRegistrationCode();
      // remove whitespace in the registration code before using it
      registrationCode.replaceAll("\\s", "").getChars(0, 9, Str, 0);
    }

    return new String(Str);
  }

  public boolean isThereDuplicatePartner(Partner partner) {
    return isThereDuplicatePartnerQuery(partner, false) != null;
  }

  /**
   * Search for the sale price list for the current date in the partner.
   *
   * @param partner
   * @return the sale price list for the partner null if no active price list has been found
   */
  @Override
  public PriceList getSalePriceList(Partner partner) {
    PartnerPriceList partnerPriceList = partner.getSalePartnerPriceList();
    if (partnerPriceList == null) {
      return null;
    }
    Set<PriceList> priceListSet = partnerPriceList.getPriceListSet();
    if (priceListSet == null) {
      return null;
    }
    LocalDate today =
        appBaseService.getTodayDate(
            Optional.ofNullable(AuthUtils.getUser()).map(User::getActiveCompany).orElse(null));
    List<PriceList> candidatePriceListList = new ArrayList<>();
    for (PriceList priceList : priceListSet) {
      LocalDate beginDate =
          priceList.getApplicationBeginDate() != null
              ? priceList.getApplicationBeginDate()
              : LocalDate.MIN;
      LocalDate endDate =
          priceList.getApplicationEndDate() != null
              ? priceList.getApplicationEndDate()
              : LocalDate.MAX;
      if (beginDate.compareTo(today) <= 0 && today.compareTo(endDate) <= 0) {
        candidatePriceListList.add(priceList);
      }
    }

    // if we found multiple price list, then the user will have to select one
    if (candidatePriceListList.size() == 1) {
      return candidatePriceListList.get(0);
    } else {
      return null;
    }
  }

  /**
   * Get the partner Localization.code. If null, return the default partner locale.
   *
   * @param partner
   * @return
   */
  @Override
  public String getPartnerLocale(Partner partner) {

    String locale = null;

    if (partner != null && partner.getLocalization() != null) {
      locale = partner.getLocalization().getCode();
    }
    if (!Strings.isNullOrEmpty(locale)) {
      return locale;
    }

    return appBaseService.getDefaultPartnerLocale();
  }

  /**
   * Normalize phone number.
   *
   * @param phoneNumber
   * @return
   */
  @Override
  public String normalizePhoneNumber(String phoneNumber) {
    return StringUtils.isBlank(phoneNumber) ? null : phoneNumber.replaceAll("\\s|\\.|-", "");
  }

  /**
   * Check phone number.
   *
   * @param phoneNumber
   * @return
   */
  @Override
  public boolean checkPhoneNumber(String phoneNumber) {
    return StringUtils.isBlank(phoneNumber)
        ? false
        : phoneNumberPattern.matcher(phoneNumber).matches();
  }

  /**
   * Get phone number field name.
   *
   * @param actionName
   * @return
   */
  @Override
  public String getPhoneNumberFieldName(String actionName) {
    Preconditions.checkNotNull(actionName, I18n.get("Action name cannot be null."));
    return actionName.substring(actionName.lastIndexOf('-') + 1);
  }

  public Partner isThereDuplicatePartnerInArchive(Partner partner) {
    return isThereDuplicatePartnerQuery(partner, true);
  }

  protected Partner isThereDuplicatePartnerQuery(Partner partner, boolean isInArchived) {
    return isThereDuplicatePartnerQuery(partner, isInArchived, false);
  }

  protected Partner isThereDuplicatePartnerQuery(
      Partner partner, boolean isInArchived, boolean contactOnly) {
    Query<Partner> partnerQuery = getDuplicatePartnerQuery(partner, isInArchived, contactOnly);
    return partnerQuery != null ? partnerQuery.fetchOne() : null;
  }

  protected Query<Partner> getDuplicatePartnerQuery(
      Partner partner, boolean isInArchived, boolean contactOnly) {
    String newName = this.computeSimpleFullName(partner);
    if (Strings.isNullOrEmpty(newName)) {
      return null;
    }
    Long partnerId = partner.getId();
    String filter =
        "lower(self.simpleFullName) = lower(:newName) "
            + "and self.partnerTypeSelect = :_partnerTypeSelect ";
    if (partnerId != null) {
      filter += "and self.id != :partnerId ";
    }
    if (contactOnly) {
      filter += "and self.isContact = true ";
    }
    if (isInArchived) {
      filter += "and self.archived = true ";
    } else {
      filter += "and ( self.archived != true OR self.archived is null ) ";
    }

    Query<Partner> partnerQuery =
        partnerRepo
            .all()
            .filter(filter)
            .bind("newName", newName)
            .bind("_partnerTypeSelect", partner.getPartnerTypeSelect());
    if (partnerId != null) {
      partnerQuery = partnerQuery.bind("partnerId", partnerId);
    }
    return partnerQuery;
  }

  @Override
  public List<Partner> getParentPartnerList(Partner partner) {
    List<Partner> parentPartnerList = getFilteredPartners(partner);
    parentPartnerList.removeAll(getPartnerExemptionList(partner, parentPartnerList, 0));
    return parentPartnerList;
  }

  @Override
  public List<Partner> getFilteredPartners(Partner partner) {
    List<Long> companySet =
        ObjectUtils.notEmpty(partner.getCompanySet())
            ? partner.getCompanySet().stream().map(Company::getId).collect(Collectors.toList())
            : List.of(0l);
    return partnerRepo
        .all()
        .filter(
            "self.isContact = false "
                + "AND self.partnerTypeSelect = :partnerType "
                + "AND self in (SELECT p FROM Partner p join p.companySet c where c.id in :companySet) ")
        .bind("partnerType", PartnerRepository.PARTNER_TYPE_COMPANY)
        .bind("companySet", companySet)
        .fetch();
  }

  @Override
  public List<Partner> getContactFilteredPartners(Partner partner) {
    List<Long> companySet =
        ObjectUtils.notEmpty(partner.getCompanySet())
            ? partner.getCompanySet().stream().map(Company::getId).collect(Collectors.toList())
            : List.of(0l);
    return partnerRepo
        .all()
        .filter(
            "self.isContact = true "
                + "AND self in (SELECT p FROM Partner p join p.companySet c where c.id in :companySet) ")
        .bind("companySet", companySet)
        .fetch();
  }

  protected List<Partner> getPartnerExemptionList(
      Partner partner, List<Partner> parentPartnerList, int counter) {
    List<Partner> partnerExemptionList = new ArrayList<>();
    partnerExemptionList.add(partner);

    List<Partner> filteredList = new ArrayList<>();
    filteredList.add(partner);

    while (ObjectUtils.notEmpty(filteredList) && counter < MAX_LEVEL_OF_PARTNER) {
      counter++;
      filteredList = getPartnerExemptionSubList(filteredList, parentPartnerList);
      partnerExemptionList.addAll(filteredList);
    }
    return partnerExemptionList;
  }

  protected List<Partner> getPartnerExemptionSubList(
      List<Partner> partnerCheckList, List<Partner> parentPartnerList) {
    return parentPartnerList.stream()
        .filter(p -> partnerCheckList.contains(p.getParentPartner()))
        .collect(Collectors.toList());
  }

  @Override
  public String checkIfRegistrationCodeExists(Partner partner) {
    String message = "";
    String registrationCode =
        RegistrationCodeHelper.normalizeRegistrationCode(partner.getRegistrationCode());
    if (StringUtils.isBlank(registrationCode)) {
      return message;
    }
    Query<Partner> query = partnerRepo.all();
    StringBuilder filter =
        new StringBuilder(
            RegistrationCodeHelper.getNormalizedRegistrationCodeExpression("self.registrationCode")
                + " = :registrationCode");
    if (partner.getId() != null) {
      filter.append(" AND self.id != :id");
    }

    query = query.filter(filter.toString());

    query = query.bind("registrationCode", registrationCode);
    if (partner.getId() != null) {
      query = query.bind("id", partner.getId());
    }

    Partner existingPartner = query.fetchOne();

    if (existingPartner != null) {
      message =
          String.format(
              I18n.get(BaseExceptionMessage.PARTNER_REGISTRATION_CODE_ALREADY_EXISTS),
              existingPartner.getFullName());
    }

    return message;
  }

  @Override
  public void setDefaultPartnerAddress(Partner partner) {
    List<PartnerAddress> partnerAddressList = partner.getPartnerAddressList();
    if (CollectionUtils.isNotEmpty(partnerAddressList) && partnerAddressList.size() == 1) {
      PartnerAddress partnerAddress = partnerAddressList.get(0);
      partnerAddress.setIsDefaultAddr(true);
      partnerAddress.setIsDeliveryAddr(true);
      partnerAddress.setIsInvoicingAddr(true);
    }
  }
}
