import play.sbt.routes.RoutesKeys
import sbt.Def
import sbt.Tests.{Group, SubProcess}
import scoverage.ScoverageKeys
import uk.gov.hmrc.versioning.SbtGitVersioning.autoImport.majorVersion
import uk.gov.hmrc.DefaultBuildSettings

lazy val appName: String = "digital-disclosure-service-frontend"

ThisBuild / majorVersion := 0

ThisBuild / scalaVersion := "3.7.1"


lazy val microservice = (project in file("."))
  .enablePlugins(PlayScala, SbtDistributablesPlugin)
  .disablePlugins(JUnitXmlReportPlugin) //Required to prevent https://github.com/scalatest/scalatest/issues/1427
  .settings(inConfig(Test)(testSettings) *)
  .settings(ThisBuild / useSuperShell := false)
  .settings(
    name := appName,
    RoutesKeys.routesImport ++= Seq(
      "models._",
      "uk.gov.hmrc.play.bootstrap.binders.RedirectUrl",
      "java.util.UUID"
    ),
    TwirlKeys.templateImports ++= Seq(
      "play.twirl.api.HtmlFormat",
      "play.twirl.api.HtmlFormat._",
      "uk.gov.hmrc.govukfrontend.views.html.components._",
      "uk.gov.hmrc.hmrcfrontend.views.html.components._",
      "uk.gov.hmrc.hmrcfrontend.views.html.helpers._",
      "uk.gov.hmrc.hmrcfrontend.views.config._",
      "views.ViewUtils._",
      "models.Mode",
      "controllers.routes._",
      "viewmodels.govuk.all._"
    ),
    PlayKeys.playDefaultPort := 15003,
    ScoverageKeys.coverageExcludedPackages := """<empty>;.*models.*;""",
    ScoverageKeys.coverageExcludedFiles := "<empty>;Reverse.*;.*handlers.*;.*components.*;" +
      ".*Routes.*;.*viewmodels.govuk.*;",
    ScoverageKeys.coverageMinimumStmtTotal := 90,
    ScoverageKeys.coverageFailOnMinimum := true,
    ScoverageKeys.coverageHighlighting := true,
    scalacOptions ++= Seq(
      "-feature",
      "-Wconf:cat=deprecation:silent,cat=feature:silent,src=target/.*:silent",
      "-Wconf:msg=Unreachable case except for null:silent"
    ),
    libraryDependencies ++= AppDependencies(),
    excludeDependencies += ExclusionRule("org.lz4", "lz4-java"),
    excludeDependencies += ExclusionRule("com.rabbitmq", "amqp-client"),
    retrieveManaged := true,
    // concatenate js
    Concat.groups := Seq(
      "javascripts/application.js" ->
        group(Seq(
          "javascripts/jquery-3.6.0.min.js",
          "javascripts/app.js",
          "javascripts/libraries/location-autocomplete.min.js",
          "javascripts/autocomplete.js"
        ))
    ),
    pipelineStages := Seq(digest),
    // below line required to force asset pipeline to operate in dev rather than only prod
    Assets / pipelineStages := Seq(concat),
    scalacOptions ~= (_.distinct)
  )

def oneForkedJvmPerPackage(tests: Seq[TestDefinition]) =
  tests.groupBy(_.name.takeWhile(_ != '.')).map { testPackage =>
    new Group(
      testPackage._1,
      testPackage._2,
      SubProcess(ForkOptions().withRunJVMOptions(Vector(s"-Dtest.name=${testPackage._1}")))
    )
  }.toSeq

lazy val testSettings: Seq[Def.Setting[?]] = Seq(
  fork := true,
  testGrouping := oneForkedJvmPerPackage((Test / definedTests).value),
  unmanagedSourceDirectories += baseDirectory.value / "test-utils"
)

lazy val it = project
  .enablePlugins(play.sbt.PlayScala)
  .dependsOn(microservice % "test->test")
  .settings(DefaultBuildSettings.itSettings())
  .settings(excludeDependencies += ExclusionRule("com.rabbitmq", "amqp-client"))
