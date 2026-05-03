import cats.arrow.FunctionK
import cats.effect._
import cats.effect.std.Console
import cats.nio.file.Files
import cats.syntax.all._
import cats.{MonadThrow, Parallel, ~>}
import config.AppConfig.appConfigReader
import config._
import pureconfig.module.catseffect.syntax.CatsEffectConfigSource
import pureconfig.{ConfigSource, ConfigWriter}
import read.{DirDumper, DirDumperImpl}
import service.DumpService
import write.FileWriter

import java.nio.file.Path
import javax.swing.SwingUtilities

class DumperGui[F[_]: Files: Console: MonadThrow: Async: Parallel](implicit toIO: F ~> IO) {
  def run: F[Unit] = for {
    config <- ConfigSource.default.loadF[F, AppConfig]().attempt.map(_.toOption)
    implicit0(reader: DirDumper[F])  = new DirDumperImpl[F]()
    implicit0(writer: FileWriter[F]) = FileWriter.make[F]
    dumpService                      = DumpService.make[F]
    settingsDeferred <- Deferred[F, PathsSettings]
    excludesDeferred <- Deferred[F, ExcludedConfig]
    _ <- Async[F].delay {
      SwingUtilities.invokeLater(() => {
        val frame = new FileMergeFrame(config.map(_.settings), settingsDeferred)
        frame.setVisible(true)
      })
    }
    userInput <- settingsDeferred.get

    _ <- Async[F].delay {
      SwingUtilities.invokeLater(() => {
        val frame = new ExclusionFrame(config.map(_.excludedConfig), excludesDeferred)
        frame.setVisible(true)
      })
    }
    excludes <- excludesDeferred.get

    main = dumpService
      .dumpFiles(
        userInput.sourceDir.toAbsolutePath.toString,
        userInput.destDir.resolve(userInput.fileName).toString,
        excludes.excludedPaths.toList,
      )
      .attempt
      .flatMap(_.fold(e => Console[F].println(s"Operation was unsuccessful: $e"), _.pure[F]))
    newCfg = AppConfig(userInput, excludes)
    updateConf = writer.write(
      Path.of("src/main/resources").resolve("application.conf"),
      ConfigWriter[AppConfig].to(newCfg).render(),
    )
    _ <- (main, updateConf).parMapN((r, _) => r)
  } yield ()
}

object Main extends IOApp.Simple {

  override def run: IO[Unit] = new DumperGui[IO]().run

  implicit val ioToIo: IO ~> IO = FunctionK.id
}
