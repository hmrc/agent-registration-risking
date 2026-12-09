/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.agentriskingbackend.shared.companieshouse

import play.api.libs.json.Format
import play.api.libs.json.Json

final case class CompaniesHouseOfficerIdentification(
  identificationType: Option[String],
  legalAuthority: Option[String],
  legalForm: Option[String],
  placeRegistered: Option[String],
  registrationNumber: Option[String]
)

object CompaniesHouseOfficerIdentification:
  given Format[CompaniesHouseOfficerIdentification] = Json.format[CompaniesHouseOfficerIdentification]
