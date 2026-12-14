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
package com.axelor.apps.talent.exception;

public final class TalentExceptionMessage {

  private TalentExceptionMessage() {}

  public static final String INVALID_DATE_RANGE = /*$$(*/
      "Invalid dates. From date must be before to date." /*)*/;

  public static final String INVALID_TR_DATE = /*$$(*/
      "Training dates must be under training session date range." /*)*/;

  public static final String NO_EVENT_GENERATED = /*$$(*/
      "No Training register is generated because selected employees don't have any user." /*)*/;

  public static final String APPRAISAL_NO_MESSAGE_TEMPLATE = /*$$(*/
      "No message template is configured for appraisals, the appraisal cannot be sent." /*)*/;

  public static final String APPRAISAL_NO_EMAIL_ACCOUNT = /*$$(*/
      "No email account is configured for sending, the appraisal cannot be sent." /*)*/;

  public static final String APPRAISALS_NOT_SENT = /*$$(*/
      "The appraisals of the following employees were not sent because they have no email address on the contact partner: %s" /*)*/;
}
