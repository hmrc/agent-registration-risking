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

trait TdBase { dependencies: (TdTime) =>

  def internalUserId: InternalUserId = InternalUserId("internal-user-id-12345")
  def linkId: LinkId = LinkId("link-id-12345")
  def riskingCaseReference: RiskingCaseReference = RiskingCaseReference("RISREF123")
  def arn: Arn = Arn("TARN0000001")

}
