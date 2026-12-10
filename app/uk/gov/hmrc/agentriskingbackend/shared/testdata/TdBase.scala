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

package uk.gov.hmrc.agentriskingbackend.shared.testdata

import uk.gov.hmrc.agentriskingbackend.shared.Arn
import uk.gov.hmrc.agentriskingbackend.shared.InternalUserId
import uk.gov.hmrc.agentriskingbackend.shared.LinkId
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseReference
import uk.gov.hmrc.agentriskingbackend.shared.GroupId
import uk.gov.hmrc.agentriskingbackend.shared.Nino
import uk.gov.hmrc.agentriskingbackend.shared.PersonReference
import uk.gov.hmrc.agentriskingbackend.shared.SaUtr
import uk.gov.hmrc.agentriskingbackend.shared.TelephoneNumber
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualProvidedDetailsId
import uk.gov.hmrc.auth.core.ConfidenceLevel
import uk.gov.hmrc.auth.core.retrieve.Credentials

trait TdBase { dependencies: (TdTime) =>

  def internalUserId: InternalUserId = InternalUserId("internal-user-id-12345")
  def linkId: LinkId = LinkId("link-id-12345")
  def riskingCaseReference: RiskingCaseReference = RiskingCaseReference("RISREF123")
  def arn: Arn = Arn("TARN0000001")

  def individualProvidedDetailsId: IndividualProvidedDetailsId = IndividualProvidedDetailsId("test-individual-provided-details-id")

  def personReference: PersonReference = PersonReference("1234567890")

  def credentials: Credentials = Credentials(
    providerId = "cred-id-12345",
    providerType = "GovernmentGateway"
  )

  def confidenceLevel250: ConfidenceLevel = ConfidenceLevel.L250

  def confidenceLevel50: ConfidenceLevel = ConfidenceLevel.L50

  def nino: Nino = Nino("AB123456C")

  def saUtr: SaUtr = SaUtr("1234567895")

  def groupId: GroupId = GroupId("group-id-12345")

  def telephoneNumber: TelephoneNumber = TelephoneNumber("(+44) 10794554342")

}
