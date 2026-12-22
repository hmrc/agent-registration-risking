/*
 * Copyright 2025 HM Revenue & Customs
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

package uk.gov.hmrc.agentregistration.shared.dataintegrity

import uk.gov.hmrc.agentregistration.shared.risking.RiskingOutcomeApplication
import uk.gov.hmrc.agentregistration.shared.*
import uk.gov.hmrc.agentregistration.shared.individual.IndividualProvidedDetails
import uk.gov.hmrc.agentregistration.shared.util.InstantExtensions.toLocalDate
import uk.gov.hmrc.common.shared.util.SafeEquals.*

import java.time.Instant

object DataIntegrity:

  def violations(agentApplication: AgentApplication): Seq[String] =
    val found: Seq[String] =
      agentApplication.riskingOutcomeApplication match
        case Some(fixable: RiskingOutcomeApplication.FailedFixable) if fixable.reSubmittedAt.isDefined => Resubmission.violations(agentApplication)
        case _ => FirstSubmission.violations(agentApplication)
    (found ++ temporalViolations(agentApplication))
      .map(message => s"integrity check failed [applicationReference=${agentApplication.applicationReference.value}]: $message")

  /** Needs both because an individual holds the application's id but not its `createdAt`. */
  def violations(
    individualProvidedDetails: IndividualProvidedDetails,
    agentApplication: AgentApplication
  ): Seq[String] = Seq(
    requireThat(
      individualProvidedDetails.agentApplicationId === agentApplication._id,
      s"individual belongs to ${individualProvidedDetails.agentApplicationId.value}, not to this application"
    ),
    requireThat(
      individualProvidedDetails.createdAt.isAfter(agentApplication.createdAt),
      s"createdAt ${individualProvidedDetails.createdAt} should be after the application was created at ${agentApplication.createdAt}"
    )
  ).flatten
    .map(message => s"integrity check failed [personReference=${individualProvidedDetails.personReference.value}]: $message")

  /** Checks only that set times could occur in order. State rules decide which fields are required. */
  private def temporalViolations(agentApplication: AgentApplication): Seq[String] =
    def after(
      later: Option[Instant],
      earlier: Option[Instant],
      description: String
    ): Option[String] =
      for
        laterInstant <- later
        earlierInstant <- earlier
        violation <- requireThat(laterInstant.isAfter(earlierInstant), s"$description, but $laterInstant is not after $earlierInstant")
      yield violation

    val createdAt: Option[Instant] = Some(agentApplication.createdAt)
    Seq(
      after(
        agentApplication.applicationExpiresAt,
        createdAt,
        "an application expires after it is created"
      ),
      after(
        agentApplication.submittedAt,
        createdAt,
        "an application is submitted after it is created"
      ),
      after(
        agentApplication.expiredAt,
        createdAt,
        "an application is marked expired after it is created"
      ),
      after(
        agentApplication.postExpiryGracePeriodEndsAt,
        agentApplication.expiredAt,
        "the grace period ends after the application expired"
      ),
      after(
        reSubmittedAt(agentApplication),
        agentApplication.submittedAt,
        "an application is resubmitted after it is first submitted"
      )
    ).flatten

  private def reSubmittedAt(agentApplication: AgentApplication): Option[Instant] = agentApplication.riskingOutcomeApplication.flatMap {
    case fixable: RiskingOutcomeApplication.FailedFixable => fixable.reSubmittedAt
    case _ => None
  }

  private def requireThat(
    condition: Boolean,
    message: => String
  ): Option[String] = if !condition then Some(message) else None

  private def violationsBeforeSubmission(agentApplication: AgentApplication)(using state: ApplicationState): Seq[String] =
    Seq(
      requireThat(agentApplication.applicationExpiresAt.isDefined, s"applicationExpiresAt should be defined in $state state"),
      requireThat(agentApplication.submittedAt.isEmpty, s"submittedAt should not be defined in $state state"),
      requireThat(agentApplication.riskingOutcomeApplication.isEmpty, s"riskingOutcomeApplication should not be defined in $state state"),
      requireThat(agentApplication.riskingOutcomeEntity.isEmpty, s"riskingOutcomeEntity should not be defined in $state state"),
      requireThat(agentApplication.expiredEmailSentAt.isEmpty, s"expiredEmailSentAt should not be defined in $state state"),
      requireThat(agentApplication.deletionEmailSentAt.isEmpty, s"deletionEmailSentAt should not be defined in $state state")
    ).flatten

  /** deployment of v0.335.0 of agent-registration-frontend on 15 June 2026 13:57 added the global ASA enrolment check so we don't log errors if it's missing
    * for application submitted before that date
    */
  private def globalAsaEnrolmentCheckDeployed: Instant = Instant.parse("2026-06-15T13:57:00Z")

  private def violationsAfterSubmission(agentApplication: AgentApplication)(using state: ApplicationState): Seq[String] =
    violationsInSubmittedDetails(agentApplication) ++
      Seq(
        requireThat(agentApplication.expiredEmailSentAt.isEmpty, s"expiredEmailSentAt should not be defined in $state state"),
        requireThat(agentApplication.deletionEmailSentAt.isEmpty, s"deletionEmailSentAt should not be defined in $state state")
      ).flatten

  private def violationsInSubmittedDetails(agentApplication: AgentApplication)(using state: ApplicationState): Seq[String] =
    Seq(
      requireThat(agentApplication.applicationExpiresAt.isEmpty, s"applicationExpiresAt should not be defined in $state state"),
      requireThat(agentApplication.submittedAt.isDefined, s"submittedAt should be defined in $state state"),
      requireThat(businessDetailsDefined(agentApplication), s"businessDetails should be defined in $state state"),
      requireThat(agentApplication.applicantContactDetails.isDefined, s"applicantContactDetails should be defined in $state state"),
      requireThat(agentApplication.applicantContactDetails.forall(_.isComplete), s"applicantContactDetails should be complete in $state state"),
      requireThat(agentApplication.amlsDetails.isDefined, s"amlsDetails should be defined in $state state"),
      requireThat(agentApplication.amlsDetails.forall(_.isComplete), s"amlsDetails should be complete in $state state"),
      requireThat(agentApplication.agentDetails.isDefined, s"agentDetails should be defined in $state state"),
      requireThat(agentApplication.agentDetails.forall(_.isComplete), s"agentDetails should be complete in $state state"),
      requireThat(agentApplication.refusalToDealWithCheckResult.isDefined, s"refusalToDealWithCheckResult should be defined in $state state"),
      requireThat(
        agentApplication.globalAsaEnrolmentCheckResult.isDefined | agentApplication.getSubmittedAt.isBefore(globalAsaEnrolmentCheckDeployed),
        s"globalAsaEnrolmentCheckResult should be defined in $state state"
      ),
      requireThat(agentApplication.vrns.isDefined, s"vrns should be defined in $state state"),
      requireThat(agentApplication.payeRefs.isDefined, s"payeRefs should be defined in $state state")
    ).flatten

  private object FirstSubmission:

    def violations(agentApplication: AgentApplication): Seq[String] =
      agentApplication.applicationState match
        case ApplicationState.Started => whenStarted(agentApplication)
        case ApplicationState.GrsDataReceived => whenGrsDataReceived(agentApplication)
        case ApplicationState.SentForRisking | ApplicationState.SentToMinerva => whenAwaitingRiskingOutcome(agentApplication)
        case ApplicationState.RiskingCompleted => whenRiskingCompleted(agentApplication)
        case ApplicationState.Expired => whenExpired(agentApplication)

    private def whenStarted(agentApplication: AgentApplication): Seq[String] =
      given ApplicationState = ApplicationState.Started
      violationsBeforeSubmission(agentApplication)

    private def whenExpired(agentApplication: AgentApplication): Seq[String] =
      given ApplicationState = ApplicationState.Expired
      if agentApplication.isAfterSentForRisking
      then violationsWhenExpiredAfterSubmission(agentApplication) ++ violationsInExpiryDetails(agentApplication)
      else violationsWhenExpiredBeforeSubmission(agentApplication) ++ violationsInExpiryDetails(agentApplication)

    private def violationsWhenExpiredBeforeSubmission(agentApplication: AgentApplication)(using state: ApplicationState): Seq[String] =
      Seq(
        requireThat(agentApplication.applicationExpiresAt.isEmpty, s"applicationExpiresAt should not be defined in $state state"),
        requireThat(agentApplication.riskingOutcomeApplication.isEmpty, s"riskingOutcomeApplication should not be defined in $state state"),
        requireThat(agentApplication.riskingOutcomeEntity.isEmpty, s"riskingOutcomeEntity should not be defined in $state state")
      ).flatten

    private def violationsWhenExpiredAfterSubmission(agentApplication: AgentApplication)(using state: ApplicationState): Seq[String] =
      violationsInSubmittedDetails(agentApplication) ++
        Seq(
          requireThat(isFailedFixable(agentApplication), s"riskingOutcomeApplication should be FailedFixable in $state state after submission"),
          requireThat(agentApplication.riskingOutcomeEntity.isDefined, s"riskingOutcomeEntity should be defined in $state state after submission")
        ).flatten

    private def isFailedFixable(agentApplication: AgentApplication): Boolean =
      agentApplication.riskingOutcomeApplication match
        case Some(_: RiskingOutcomeApplication.FailedFixable) => true
        case _ => false

    private def violationsInExpiryDetails(agentApplication: AgentApplication)(using state: ApplicationState): Seq[String] =
      Seq(
        requireThat(agentApplication.postExpiryGracePeriodEndsAt.isDefined, s"postExpiryGracePeriodEndsAt should be defined in $state state"),
        requireThat(agentApplication.expiredAt.isDefined, s"expiredAt should be defined in $state state"),
        requireThat(expiredBeforeGracePeriodEnds(agentApplication), s"expiredAt should not be after postExpiryGracePeriodEndsAt in $state state"),
        requireThat(expiredEmailNotSentBeforeExpiry(agentApplication), s"expiredEmailSentAt should not be before expiredAt in $state state"),
        requireThat(
          deletionEmailNotSentBeforeGracePeriodEnds(agentApplication),
          s"deletionEmailSentAt should not be before postExpiryGracePeriodEndsAt in $state state"
        )
      ).flatten

    private def expiredBeforeGracePeriodEnds(agentApplication: AgentApplication): Boolean =
      (agentApplication.expiredAt, agentApplication.postExpiryGracePeriodEndsAt) match
        case (Some(expiredAt), Some(postExpiryGracePeriodEndsAt)) => !expiredAt.isAfter(postExpiryGracePeriodEndsAt)
        case _ => true

    private def expiredEmailNotSentBeforeExpiry(agentApplication: AgentApplication): Boolean =
      (agentApplication.expiredEmailSentAt, agentApplication.expiredAt) match
        case (Some(expiredEmailSentAt), Some(expiredAt)) => !expiredEmailSentAt.isBefore(expiredAt)
        case _ => true

    private def deletionEmailNotSentBeforeGracePeriodEnds(agentApplication: AgentApplication): Boolean =
      (agentApplication.deletionEmailSentAt, agentApplication.postExpiryGracePeriodEndsAt) match
        case (Some(deletionEmailSentAt), Some(postExpiryGracePeriodEndsAt)) =>
          !deletionEmailSentAt.toLocalDate.isBefore(postExpiryGracePeriodEndsAt.toLocalDate)
        case _ => true

    private def whenGrsDataReceived(agentApplication: AgentApplication): Seq[String] =
      given state: ApplicationState = ApplicationState.GrsDataReceived
      violationsBeforeSubmission(agentApplication) ++
        requireThat(businessDetailsDefined(agentApplication), s"businessDetails should be defined in $state state")

    private def whenAwaitingRiskingOutcome(agentApplication: AgentApplication): Seq[String] =
      given state: ApplicationState = agentApplication.applicationState
      violationsAfterSubmission(agentApplication) ++
        Seq(
          requireThat(
            agentApplication.riskingOutcomeApplication.isEmpty,
            s"riskingOutcomeApplication should not be defined in $state state during first submission"
          ),
          requireThat(agentApplication.riskingOutcomeEntity.isEmpty, s"riskingOutcomeEntity should not be defined in $state state during first submission")
        ).flatten

  private object Resubmission:

    def violations(agentApplication: AgentApplication): Seq[String] =
      agentApplication.applicationState match
        case ApplicationState.SentForRisking | ApplicationState.SentToMinerva => whenAwaitingRiskingOutcome(agentApplication)
        case ApplicationState.RiskingCompleted => whenRiskingCompleted(agentApplication)
        case other => Seq(s"resubmission-in-flight is only valid in SentForRisking, SentToMinerva or RiskingCompleted, found $other")

    private def whenAwaitingRiskingOutcome(agentApplication: AgentApplication): Seq[String] =
      given state: ApplicationState = agentApplication.applicationState
      // riskingOutcomeApplication is already guaranteed by the dispatch in `violations`, so only riskingOutcomeEntity is asserted here.
      violationsAfterSubmission(agentApplication) ++
        requireThat(agentApplication.riskingOutcomeEntity.isDefined, s"riskingOutcomeEntity should be preserved in $state state during resubmission")

  private def whenRiskingCompleted(agentApplication: AgentApplication): Seq[String] =
    given ApplicationState = ApplicationState.RiskingCompleted
    violationsAfterSubmission(agentApplication) ++
      Seq(
        requireThat(agentApplication.riskingOutcomeApplication.isDefined, "riskingOutcomeApplication should be defined in RiskingCompleted state"),
        requireThat(agentApplication.riskingOutcomeEntity.isDefined, "riskingOutcomeEntity should be defined in RiskingCompleted state")
      ).flatten

  private def businessDetailsDefined(agentApplication: AgentApplication): Boolean =
    agentApplication match
      case a: AgentApplicationSoleTrader => a.businessDetails.isDefined
      case a: AgentApplicationLlp => a.businessDetails.isDefined
      case a: AgentApplicationLimitedCompany => a.businessDetails.isDefined
      case a: AgentApplicationGeneralPartnership => a.businessDetails.isDefined
      case a: AgentApplicationLimitedPartnership => a.businessDetails.isDefined
      case a: AgentApplicationScottishLimitedPartnership => a.businessDetails.isDefined
      case a: AgentApplicationScottishPartnership => a.businessDetails.isDefined
