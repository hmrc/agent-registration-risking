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

package uk.gov.hmrc.agentriskingbackend.shared

import uk.gov.hmrc.agentriskingbackend.shared.agentdetails.AgentDetails
import uk.gov.hmrc.agentriskingbackend.shared.amls.AmlsDetails
import uk.gov.hmrc.agentriskingbackend.shared.lists.FiveOrLess
import uk.gov.hmrc.agentriskingbackend.shared.lists.NumberOfCompaniesHouseOfficers
import uk.gov.hmrc.agentriskingbackend.shared.lists.NumberOfIndividuals
import uk.gov.hmrc.agentriskingbackend.shared.lists.NumberOfPartners
import uk.gov.hmrc.agentriskingbackend.shared.util.DisjointUnions
import uk.gov.hmrc.agentriskingbackend.shared.util.Errors.getOrThrowExpectedDataMissing

import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/** Risking case. Every case has these, whether or not the agent has told us their business type.
  */
sealed trait RiskingCase:

  def riskingCaseReference: RiskingCaseReference
  def arn: Arn
  def createdAt: Instant
  def riskingCaseState: RiskingCaseState
  def riskingSubmissionDueDate: LocalDate

/** Risking case created by ensure-risking, before the agent has told us their business type.
  */
final case class RiskingCaseSeed(
  override val riskingCaseReference: RiskingCaseReference,
  override val arn: Arn,
  override val createdAt: Instant,
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate
)
extends RiskingCase

/** Risking case with a business type. This represents the data entered by a user for sending to risking.
  */
sealed trait RiskingCaseWithBusinessType
extends RiskingCase:

  def internalUserId: InternalUserId
  def utr: Utr
  def linkId: LinkId
  def submittedAt: Option[Instant]
  def businessType: BusinessType
  def userRole: Option[UserRole]
  def amlsDetails: Option[AmlsDetails]
  def agentDetails: Option[AgentDetails]
  def hmrcStandardForAgentsAgreed: StateOfAgreement
  def numberOfIndividuals: Option[NumberOfIndividuals] // all risking cases require this, sole traders will have a list of one
  def hasOtherRelevantIndividuals: Option[Boolean]

  /* vrns and payeRefs can have three states: None (we haven't called the API yet), Some(List.empty) (we called the API but there were no vrns/ payeRefs)
   and Some(List(...)) (we called the api and got back a list of vrns/ payeRefs)
   */
  def vrns: Option[List[Vrn]]
  def payeRefs: Option[List[PayeRef]]

  /* derived stuff: */
  val lastUpdated: Instant = Instant.now(Clock.systemUTC())

  val isAfterSentForRisking: Boolean = submittedAt.isDefined

  val isBeforeSentForRisking: Boolean = !isAfterSentForRisking

  def getUserRole: UserRole = userRole.getOrElse(expectedDataNotDefinedError("userRole"))
  def getAgentDetails: AgentDetails = agentDetails.getOrThrowExpectedDataMissing("agentDetails")
  def getAmlsDetails: AmlsDetails = amlsDetails.getOrElse(expectedDataNotDefinedError("amlsDetails"))
  def getNumberOfIndividuals: NumberOfIndividuals = numberOfIndividuals.getOrElse(
    expectedDataNotDefinedError("numberOfIndividuals")
  )

  def getSubmittedAt: Instant = submittedAt.getOrElse(expectedDataNotDefinedError("submittedAt"))

  def getVrns: List[Vrn] = vrns.getOrThrowExpectedDataMissing("vrns")

  def getPayeRefs: List[PayeRef] = payeRefs.getOrThrowExpectedDataMissing("payeRefs")

  private def as[T <: RiskingCaseWithBusinessType](using ct: reflect.ClassTag[T]): Option[T] =
    this match
      case t: T => Some(t)
      case _ => None

  private def asExpected[T <: RiskingCaseWithBusinessType](using ct: reflect.ClassTag[T]): T = as[T].getOrThrowExpectedDataMissing((
    s"The risking case is not of the expected type. Expected: ${ct.runtimeClass.getSimpleName}, Got: ${this.getClass.getSimpleName}"
  ))

  def asLlpRiskingCase: RiskingCaseForLlp = asExpected[RiskingCaseForLlp]
  def asSoleTraderRiskingCase: RiskingCaseForSoleTrader = asExpected[RiskingCaseForSoleTrader]
  def asLimitedCompanyRiskingCase: RiskingCaseForLimitedCompany = asExpected[RiskingCaseForLimitedCompany]
  def asGeneralPartnershipRiskingCase: RiskingCaseForGeneralPartnership = asExpected[RiskingCaseForGeneralPartnership]
  def asLimitedPartnershipRiskingCase: RiskingCaseForLimitedPartnership = asExpected[RiskingCaseForLimitedPartnership]
  def asScottishLimitedPartnershipRiskingCase: RiskingCaseForScottishLimitedPartnership = asExpected[RiskingCaseForScottishLimitedPartnership]
  def asScottishPartnershipRiskingCase: RiskingCaseForScottishPartnership = asExpected[RiskingCaseForScottishPartnership]

/** Risking case for Sole Trader. This final case class represents the data required for risking as a sole trader.
  */
final case class RiskingCaseForSoleTrader(
  override val utr: Utr,
  override val arn: Arn,
  override val riskingCaseReference: RiskingCaseReference,
  override val internalUserId: InternalUserId,
  override val linkId: LinkId,
  override val createdAt: Instant,
  override val submittedAt: Option[Instant],
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate,
  override val userRole: Option[UserRole],
  override val amlsDetails: Option[AmlsDetails],
  override val agentDetails: Option[AgentDetails],
  override val hmrcStandardForAgentsAgreed: StateOfAgreement,
  override val hasOtherRelevantIndividuals: Option[Boolean],
  override val vrns: Option[List[Vrn]],
  override val payeRefs: Option[List[PayeRef]]
)
extends RiskingCaseWithBusinessType:

  override val businessType: BusinessType.SoleTrader.type = BusinessType.SoleTrader
  override def numberOfIndividuals: Option[NumberOfPartners] = Some(RiskingCaseForSoleTrader.numberOfRequiredKeyIndividuals)
  def isOwner: Boolean = userRole.contains(UserRole.Owner)

private object RiskingCaseForSoleTrader:
  private val numberOfRequiredKeyIndividuals: NumberOfPartners = FiveOrLess(1)

/** Risking case for Limited Liability Partnership (Llp). This final case class represents the data required for risking as an Llp.
  */
final case class RiskingCaseForLlp(
  override val utr: Utr,
  override val arn: Arn,
  override val riskingCaseReference: RiskingCaseReference,
  override val internalUserId: InternalUserId,
  override val linkId: LinkId,
  override val createdAt: Instant,
  override val submittedAt: Option[Instant],
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate,
  override val userRole: Option[UserRole],
  override val amlsDetails: Option[AmlsDetails],
  override val agentDetails: Option[AgentDetails],
  override val hmrcStandardForAgentsAgreed: StateOfAgreement,
  override val numberOfIndividuals: Option[NumberOfCompaniesHouseOfficers],
  override val hasOtherRelevantIndividuals: Option[Boolean],
  override val vrns: Option[List[Vrn]],
  override val payeRefs: Option[List[PayeRef]]
)
extends RiskingCaseWithBusinessType:

  override val businessType: BusinessType.Partnership.LimitedLiabilityPartnership.type = BusinessType.Partnership.LimitedLiabilityPartnership

/** Risking case for Limited Company. This final case class represents the data required for risking as a Limited Company.
  */
final case class RiskingCaseForLimitedCompany(
  override val utr: Utr,
  override val arn: Arn,
  override val riskingCaseReference: RiskingCaseReference,
  override val internalUserId: InternalUserId,
  override val linkId: LinkId,
  override val createdAt: Instant,
  override val submittedAt: Option[Instant],
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate,
  override val userRole: Option[UserRole],
  override val amlsDetails: Option[AmlsDetails],
  override val agentDetails: Option[AgentDetails],
  override val hmrcStandardForAgentsAgreed: StateOfAgreement,
  override val numberOfIndividuals: Option[NumberOfCompaniesHouseOfficers],
  override val hasOtherRelevantIndividuals: Option[Boolean],
  override val vrns: Option[List[Vrn]],
  override val payeRefs: Option[List[PayeRef]]
)
extends RiskingCaseWithBusinessType:

  override val businessType: BusinessType.LimitedCompany.type = BusinessType.LimitedCompany

/** Risking case for General Partnership. This final case class represents the data required for risking as a General Partnership.
  */
final case class RiskingCaseForGeneralPartnership(
  override val utr: Utr,
  override val arn: Arn,
  override val riskingCaseReference: RiskingCaseReference,
  override val internalUserId: InternalUserId,
  override val linkId: LinkId,
  override val createdAt: Instant,
  override val submittedAt: Option[Instant],
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate,
  override val userRole: Option[UserRole],
  override val amlsDetails: Option[AmlsDetails],
  override val agentDetails: Option[AgentDetails],
  override val hmrcStandardForAgentsAgreed: StateOfAgreement,
  override val numberOfIndividuals: Option[NumberOfPartners],
  override val hasOtherRelevantIndividuals: Option[Boolean],
  override val vrns: Option[List[Vrn]],
  override val payeRefs: Option[List[PayeRef]]
)
extends RiskingCaseWithBusinessType:

  override val businessType: BusinessType.Partnership.GeneralPartnership.type = BusinessType.Partnership.GeneralPartnership

/** Risking case for Limited Partnership. This final case class represents the data required for risking as a Limited Partnership.
  */
final case class RiskingCaseForLimitedPartnership(
  override val utr: Utr,
  override val arn: Arn,
  override val riskingCaseReference: RiskingCaseReference,
  override val internalUserId: InternalUserId,
  override val linkId: LinkId,
  override val createdAt: Instant,
  override val submittedAt: Option[Instant],
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate,
  override val userRole: Option[UserRole],
  override val amlsDetails: Option[AmlsDetails],
  override val agentDetails: Option[AgentDetails],
  override val hmrcStandardForAgentsAgreed: StateOfAgreement,
  override val numberOfIndividuals: Option[NumberOfCompaniesHouseOfficers],
  override val hasOtherRelevantIndividuals: Option[Boolean],
  override val vrns: Option[List[Vrn]],
  override val payeRefs: Option[List[PayeRef]]
)
extends RiskingCaseWithBusinessType:

  override val businessType: BusinessType.Partnership.LimitedPartnership.type = BusinessType.Partnership.LimitedPartnership

final case class RiskingCaseForScottishLimitedPartnership(
  override val utr: Utr,
  override val arn: Arn,
  override val riskingCaseReference: RiskingCaseReference,
  override val internalUserId: InternalUserId,
  override val linkId: LinkId,
  override val createdAt: Instant,
  override val submittedAt: Option[Instant],
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate,
  override val userRole: Option[UserRole],
  override val amlsDetails: Option[AmlsDetails],
  override val agentDetails: Option[AgentDetails],
  override val hmrcStandardForAgentsAgreed: StateOfAgreement,
  override val numberOfIndividuals: Option[NumberOfCompaniesHouseOfficers],
  override val hasOtherRelevantIndividuals: Option[Boolean],
  override val vrns: Option[List[Vrn]],
  override val payeRefs: Option[List[PayeRef]]
)
extends RiskingCaseWithBusinessType:

  override val businessType: BusinessType.Partnership.ScottishLimitedPartnership.type = BusinessType.Partnership.ScottishLimitedPartnership

final case class RiskingCaseForScottishPartnership(
  override val utr: Utr,
  override val arn: Arn,
  override val riskingCaseReference: RiskingCaseReference,
  override val internalUserId: InternalUserId,
  override val linkId: LinkId,
  override val createdAt: Instant,
  override val submittedAt: Option[Instant],
  override val riskingCaseState: RiskingCaseState,
  override val riskingSubmissionDueDate: LocalDate,
  override val userRole: Option[UserRole],
  override val amlsDetails: Option[AmlsDetails],
  override val agentDetails: Option[AgentDetails],
  override val hmrcStandardForAgentsAgreed: StateOfAgreement,
  override val numberOfIndividuals: Option[NumberOfPartners],
  override val hasOtherRelevantIndividuals: Option[Boolean],
  override val vrns: Option[List[Vrn]],
  override val payeRefs: Option[List[PayeRef]]
)
extends RiskingCaseWithBusinessType:

  override val businessType: BusinessType.Partnership.ScottishPartnership.type = BusinessType.Partnership.ScottishPartnership

object RiskingCase:

  type IsSoleTrader = RiskingCaseForSoleTrader & RiskingCaseWithBusinessType
  type IsNotSoleTrader =
    (RiskingCaseForLimitedCompany
      | RiskingCaseForLimitedPartnership
      | RiskingCaseForLlp
      | RiskingCaseForScottishLimitedPartnership
      | RiskingCaseForGeneralPartnership
      | RiskingCaseForScottishPartnership) & RiskingCaseWithBusinessType

  type IsIncorporated =
    (RiskingCaseForLimitedCompany
      | RiskingCaseForLimitedPartnership
      | RiskingCaseForLlp
      | RiskingCaseForScottishLimitedPartnership) & RiskingCaseWithBusinessType

  type IsNotIncorporated =
    (RiskingCaseForSoleTrader
      | RiskingCaseForGeneralPartnership
      | RiskingCaseForScottishPartnership) & RiskingCaseWithBusinessType

  type IsPartnership =
    (RiskingCaseForLlp
      | RiskingCaseForGeneralPartnership
      | RiskingCaseForLimitedPartnership
      | RiskingCaseForScottishLimitedPartnership
      | RiskingCaseForScottishPartnership) & RiskingCaseWithBusinessType

  type IsNotPartnership =
    (RiskingCaseForSoleTrader
      | RiskingCaseForLimitedCompany) & RiskingCaseWithBusinessType

  /** [[IsNotIncorporated]] without sole trader. */
  type IsUnincorporatedPartnership = (RiskingCaseForGeneralPartnership | RiskingCaseForScottishPartnership) & RiskingCaseWithBusinessType

  type IsRiskingCaseWithKeyIndividuals =
    (RiskingCaseForGeneralPartnership
      | RiskingCaseForScottishPartnership
      | RiskingCaseForLimitedCompany
      | RiskingCaseForLimitedPartnership
      | RiskingCaseForLlp
      | RiskingCaseForScottishLimitedPartnership) & RiskingCaseWithBusinessType

  type IsNotRiskingCaseWithKeyIndividuals = RiskingCaseForSoleTrader & RiskingCaseWithBusinessType

  private object CompilationProofs:

    DisjointUnions.prove[
      RiskingCaseWithBusinessType,
      IsSoleTrader,
      IsNotSoleTrader
    ]
    DisjointUnions.prove[
      RiskingCaseWithBusinessType,
      IsIncorporated,
      IsNotIncorporated
    ]
    DisjointUnions.prove[
      RiskingCaseWithBusinessType,
      IsPartnership,
      IsNotPartnership
    ]
    DisjointUnions.prove[
      RiskingCaseWithBusinessType,
      IsRiskingCaseWithKeyIndividuals,
      IsNotRiskingCaseWithKeyIndividuals
    ]

  // referenced only to satisfy the "unused" check
  locally(CompilationProofs)

private inline def expectedDataNotDefinedError(key: String): Nothing = throw new RuntimeException(s"Expected $key to be defined")
