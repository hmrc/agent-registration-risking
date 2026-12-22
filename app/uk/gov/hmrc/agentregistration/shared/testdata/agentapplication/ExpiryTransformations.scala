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

package uk.gov.hmrc.agentregistration.shared.testdata.agentapplication

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import uk.gov.hmrc.agentregistration.shared.*
import uk.gov.hmrc.agentregistration.shared.risking.RiskingOutcomeApplication
import uk.gov.hmrc.agentregistration.shared.testdata.TdTime.now
import uk.gov.hmrc.agentregistration.shared.testdata.TdTime.nowAsLocalDate
import uk.gov.hmrc.agentregistration.shared.testdata.TdTime.zoneId
import uk.gov.hmrc.agentregistration.shared.testdata.agentapplication.DataIntegrityAssertion.assertDataIntegrity
import uk.gov.hmrc.agentregistration.shared.testdata.agentapplication.TdAgentApplicationTime.daysToSubmitApplication
import uk.gov.hmrc.agentregistration.shared.testdata.agentapplication.TdAgentApplicationTime.daysToTakeCorrectiveAction
import uk.gov.hmrc.agentregistration.shared.testdata.agentapplication.TdAgentApplicationTime.expiryReminderPeriod
import uk.gov.hmrc.agentregistration.shared.testdata.agentapplication.TdAgentApplicationTime.postExpiryGracePeriod
import uk.gov.hmrc.agentregistration.shared.util.InstantExtensions.toLocalDate
import uk.gov.hmrc.common.shared.util.SafeEquals.*

/** Makes any application fixture overdue, expired or due for deletion, or any of those with its emails sent:
  * {{{
  * agentApplicationLlp.afterStarted.makeLongOverdue.makeExpired.makeDueForDeletion
  * agentApplicationLlp.afterStarted.makeOverdue.makeExpiredEmailSent.makeDeletionEmailSent
  * }}}
  */
object ExpiryTransformations:

  private val overdueBy: Duration = Duration.ofDays(7)

  private val postExpiryGracePeriodEndedBy: Duration = Duration.ofSeconds(60)

  private val daysInRisking: Duration = Duration.ofDays(7)

  extension [A <: AgentApplication](agentApplication: A)

    def makeExpiringIn(timeLeft: Duration): A =
      require(
        agentApplication.applicationExpiresAt.isDefined,
        s"only an application that still has a deadline can be expiring, and this one is ${agentApplication.applicationState} with none"
      )
      require(!timeLeft.isNegative, s"an application still expiring has time left, so `timeLeft` cannot be negative, not $timeLeft - call makeOverdueBy")
      val expiresAt: Instant = now.plus(timeLeft)
      agentApplication
        .withTimes(
          createdAt = expiresAt.minus(daysToSubmitApplication),
          applicationExpiresAt = Some(expiresAt)
        )
        .assertDataIntegrity()

    def makeDueForExpiry: A = agentApplication.makeExpiringIn(expiryReminderPeriod)

    def makeExpiryReminderEmailSent: A = agentApplication
      .makeDueForExpiry
      .withTimes(
        expiryReminderEmailSentAt = Some(now)
      )
      .assertDataIntegrity()

    def makeOverdueBy(by: Duration): A =
      require(
        agentApplication.applicationExpiresAt.isDefined,
        s"only an application that still has a deadline can become overdue, and this one is ${agentApplication.applicationState} with none"
      )
      require(!by.isNegative && !by.isZero, s"an overdue application is past its deadline, so `by` has to be positive, not $by")
      val expiresAt: Instant = now.minus(by)
      agentApplication
        .withTimes(
          createdAt = expiresAt.minus(daysToSubmitApplication),
          applicationExpiresAt = Some(expiresAt),
          expiryReminderEmailSentAt = agentApplication.expiryReminderEmailSentAt.map(_ => expiresAt.minus(expiryReminderPeriod))
        )
        .assertDataIntegrity()

    def makeOverdue: A =
      val overdue: A = agentApplication.makeOverdueBy(overdueBy)
      overdue
        .withTimes(
          expiryReminderEmailSentAt = overdue.applicationExpiresAt.map(_.minus(expiryReminderPeriod))
        )
        .assertDataIntegrity()

    def makeLongOverdue: A = agentApplication.makeOverdueBy(postExpiryGracePeriod.plus(overdueBy))

    def makeExpired: A =
      require(
        agentApplication.isOverdue,
        s"only an overdue application can be expired, and this one is ${agentApplication.applicationState} - call makeOverdue or makeCorrectiveActionLapsed"
      )
      agentApplication
        .withTimes(
          applicationExpiresAt = None,
          expiredAt = Some(now),
          postExpiryGracePeriodEndsAt = Some(now.plus(postExpiryGracePeriod)),
          applicationState = ApplicationState.Expired
        )
        .assertDataIntegrity()

    def makeExpiredEmailSent: A = agentApplication
      .makeExpired
      .withTimes(
        expiredEmailSentAt = Some(now)
      )
      .assertDataIntegrity()

    def makeDueForDeletion: A = agentApplication.withPostExpiryGracePeriodEndsAt(now.minus(postExpiryGracePeriodEndedBy))

    def makeGracePeriodEndingIn(timeLeft: Duration): A =
      require(!timeLeft.isNegative, s"`timeLeft` cannot be negative, not $timeLeft - call makeDueForDeletion")
      agentApplication.withPostExpiryGracePeriodEndsAt(now.plus(timeLeft))

    def makeDeletionEmailSent: A = agentApplication
      .makeDueForDeletion
      .withTimes(
        deletionEmailSentAt = Some(now)
      )
      .assertDataIntegrity()

    def makeCorrectiveActionExpiringIn(timeLeft: Duration): A =
      require(!timeLeft.isNegative, s"`timeLeft` cannot be negative, not $timeLeft - call makeCorrectiveActionLapsed")
      agentApplication.withCorrectiveActionExpiryDate(nowAsLocalDate.plusDays(timeLeft.toDays))

    def makeCorrectiveActionReminderEmailSent: A = agentApplication
      .makeCorrectiveActionExpiringIn(expiryReminderPeriod)
      .withTimes(
        expiryReminderEmailSentAt = Some(now)
      )
      .assertDataIntegrity()

    def makeCorrectiveActionLapsed: A = agentApplication.withCorrectiveActionExpiryDate(nowAsLocalDate.minusDays(1))

    private def isOverdue: Boolean =
      agentApplication.riskingOutcomeApplication match
        case Some(failed: RiskingOutcomeApplication.FailedFixable) =>
          agentApplication.applicationState === ApplicationState.RiskingCompleted && failed.correctiveActionExpiryDate.isBefore(nowAsLocalDate)
        case _ => agentApplication.applicationExpiresAt.exists(_.toLocalDate.isBefore(nowAsLocalDate))

    private def withPostExpiryGracePeriodEndsAt(postExpiryGracePeriodEndsAt: Instant): A =
      require(
        agentApplication.applicationState === ApplicationState.Expired,
        s"only an expired application can be due for deletion, and this one is ${agentApplication.applicationState} - call makeExpired first"
      )
      val expiredAt: Instant = postExpiryGracePeriodEndsAt.minus(postExpiryGracePeriod)
      agentApplication
        .withTimes(
          createdAt = expiredAt.minus(daysToSubmitApplication),
          submittedAt = agentApplication.submittedAt.map(_ => expiredAt.minus(daysToTakeCorrectiveAction).minus(daysInRisking)),
          expiredAt = Some(expiredAt),
          postExpiryGracePeriodEndsAt = Some(postExpiryGracePeriodEndsAt),
          expiryReminderEmailSentAt = agentApplication.expiryReminderEmailSentAt.map(_ => expiredAt.minus(expiryReminderPeriod)),
          expiredEmailSentAt = agentApplication.expiredEmailSentAt.map(_ => expiredAt)
        )
        .withRiskingOutcomeApplication(
          agentApplication.riskingOutcomeApplication.map(_.withExpiryDate(expiredAt.toLocalDate.minusDays(1)))
        )
        .assertDataIntegrity()

    private def withCorrectiveActionExpiryDate(correctiveActionExpiryDate: LocalDate): A =
      require(
        agentApplication.riskingOutcomeApplication.isDefined,
        s"only a failed application has a corrective action expiry date, and this one is ${agentApplication.applicationState} with no risking outcome"
      )
      val startOfLastDay: Instant = correctiveActionExpiryDate.atStartOfDay(zoneId).toInstant
      agentApplication
        .withTimes(
          createdAt = startOfLastDay.minus(daysToSubmitApplication),
          submittedAt = agentApplication.submittedAt.map(_ => startOfLastDay.minus(daysToTakeCorrectiveAction).minus(daysInRisking)),
          expiryReminderEmailSentAt = agentApplication.expiryReminderEmailSentAt.map(_ => startOfLastDay.minus(expiryReminderPeriod))
        )
        .withRiskingOutcomeApplication(agentApplication.riskingOutcomeApplication.map(_.withExpiryDate(correctiveActionExpiryDate)))
        .assertDataIntegrity()

    @SuppressWarnings(Array("org.wartremover.warts.AsInstanceOf"))
    private def withRiskingOutcomeApplication(riskingOutcomeApplication: Option[RiskingOutcomeApplication]): A =
      val withOutcomeChanged: AgentApplication =
        agentApplication match
          case a: AgentApplicationSoleTrader => a.copy(riskingOutcomeApplication = riskingOutcomeApplication)
          case a: AgentApplicationLlp => a.copy(riskingOutcomeApplication = riskingOutcomeApplication)
          case a: AgentApplicationLimitedCompany => a.copy(riskingOutcomeApplication = riskingOutcomeApplication)
          case a: AgentApplicationGeneralPartnership => a.copy(riskingOutcomeApplication = riskingOutcomeApplication)
          case a: AgentApplicationLimitedPartnership => a.copy(riskingOutcomeApplication = riskingOutcomeApplication)
          case a: AgentApplicationScottishLimitedPartnership => a.copy(riskingOutcomeApplication = riskingOutcomeApplication)
          case a: AgentApplicationScottishPartnership => a.copy(riskingOutcomeApplication = riskingOutcomeApplication)
      withOutcomeChanged.asInstanceOf[A]

    @SuppressWarnings(Array("org.wartremover.warts.AsInstanceOf"))
    private def withTimes(
      createdAt: Instant = agentApplication.createdAt,
      applicationExpiresAt: Option[Instant] = agentApplication.applicationExpiresAt,
      submittedAt: Option[Instant] = agentApplication.submittedAt,
      expiredAt: Option[Instant] = agentApplication.expiredAt,
      postExpiryGracePeriodEndsAt: Option[Instant] = agentApplication.postExpiryGracePeriodEndsAt,
      expiryReminderEmailSentAt: Option[Instant] = agentApplication.expiryReminderEmailSentAt,
      expiredEmailSentAt: Option[Instant] = agentApplication.expiredEmailSentAt,
      deletionEmailSentAt: Option[Instant] = agentApplication.deletionEmailSentAt,
      applicationState: ApplicationState = agentApplication.applicationState
    ): A =
      val withTimesChanged: AgentApplication =
        agentApplication match
          case a: AgentApplicationSoleTrader =>
            a.copy(
              createdAt = createdAt,
              applicationExpiresAt = applicationExpiresAt,
              submittedAt = submittedAt,
              expiredAt = expiredAt,
              postExpiryGracePeriodEndsAt = postExpiryGracePeriodEndsAt,
              expiryReminderEmailSentAt = expiryReminderEmailSentAt,
              expiredEmailSentAt = expiredEmailSentAt,
              deletionEmailSentAt = deletionEmailSentAt,
              applicationState = applicationState
            )
          case a: AgentApplicationLlp =>
            a.copy(
              createdAt = createdAt,
              applicationExpiresAt = applicationExpiresAt,
              submittedAt = submittedAt,
              expiredAt = expiredAt,
              postExpiryGracePeriodEndsAt = postExpiryGracePeriodEndsAt,
              expiryReminderEmailSentAt = expiryReminderEmailSentAt,
              expiredEmailSentAt = expiredEmailSentAt,
              deletionEmailSentAt = deletionEmailSentAt,
              applicationState = applicationState
            )
          case a: AgentApplicationLimitedCompany =>
            a.copy(
              createdAt = createdAt,
              applicationExpiresAt = applicationExpiresAt,
              submittedAt = submittedAt,
              expiredAt = expiredAt,
              postExpiryGracePeriodEndsAt = postExpiryGracePeriodEndsAt,
              expiryReminderEmailSentAt = expiryReminderEmailSentAt,
              expiredEmailSentAt = expiredEmailSentAt,
              deletionEmailSentAt = deletionEmailSentAt,
              applicationState = applicationState
            )
          case a: AgentApplicationGeneralPartnership =>
            a.copy(
              createdAt = createdAt,
              applicationExpiresAt = applicationExpiresAt,
              submittedAt = submittedAt,
              expiredAt = expiredAt,
              postExpiryGracePeriodEndsAt = postExpiryGracePeriodEndsAt,
              expiryReminderEmailSentAt = expiryReminderEmailSentAt,
              expiredEmailSentAt = expiredEmailSentAt,
              deletionEmailSentAt = deletionEmailSentAt,
              applicationState = applicationState
            )
          case a: AgentApplicationLimitedPartnership =>
            a.copy(
              createdAt = createdAt,
              applicationExpiresAt = applicationExpiresAt,
              submittedAt = submittedAt,
              expiredAt = expiredAt,
              postExpiryGracePeriodEndsAt = postExpiryGracePeriodEndsAt,
              expiryReminderEmailSentAt = expiryReminderEmailSentAt,
              expiredEmailSentAt = expiredEmailSentAt,
              deletionEmailSentAt = deletionEmailSentAt,
              applicationState = applicationState
            )
          case a: AgentApplicationScottishLimitedPartnership =>
            a.copy(
              createdAt = createdAt,
              applicationExpiresAt = applicationExpiresAt,
              submittedAt = submittedAt,
              expiredAt = expiredAt,
              postExpiryGracePeriodEndsAt = postExpiryGracePeriodEndsAt,
              expiryReminderEmailSentAt = expiryReminderEmailSentAt,
              expiredEmailSentAt = expiredEmailSentAt,
              deletionEmailSentAt = deletionEmailSentAt,
              applicationState = applicationState
            )
          case a: AgentApplicationScottishPartnership =>
            a.copy(
              createdAt = createdAt,
              applicationExpiresAt = applicationExpiresAt,
              submittedAt = submittedAt,
              expiredAt = expiredAt,
              postExpiryGracePeriodEndsAt = postExpiryGracePeriodEndsAt,
              expiryReminderEmailSentAt = expiryReminderEmailSentAt,
              expiredEmailSentAt = expiredEmailSentAt,
              deletionEmailSentAt = deletionEmailSentAt,
              applicationState = applicationState
            )
      withTimesChanged.asInstanceOf[A]

  extension (riskingOutcomeApplication: RiskingOutcomeApplication)

    private def withExpiryDate(correctiveActionExpiryDate: LocalDate): RiskingOutcomeApplication =
      val actualDecisionDate: LocalDate = correctiveActionExpiryDate.minusDays(daysToTakeCorrectiveAction.toDays)
      riskingOutcomeApplication match
        case failed: RiskingOutcomeApplication.FailedFixable =>
          failed.copy(actualDecisionDate = actualDecisionDate, correctiveActionExpiryDate = correctiveActionExpiryDate)
        case failed: RiskingOutcomeApplication.FailedNonFixable =>
          failed.copy(actualDecisionDate = actualDecisionDate, correctiveActionExpiryDate = correctiveActionExpiryDate)
        case _: RiskingOutcomeApplication.Approved =>
          throw new IllegalArgumentException("only a failed application has a corrective action expiry date, and this one is approved")
