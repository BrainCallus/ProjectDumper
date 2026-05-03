package service

import cats.MonadThrow
import cats.effect.std.Console
import cats.implicits.{catsSyntaxApplicativeError, catsSyntaxApplicativeErrorId}
import cats.nio.file.Files
import cats.syntax.flatMap._
import cats.syntax.functor._
import model.{DirView, FileView}
import read.DirDumper
import write.FileWriter

import java.nio.file.{Path, Paths}

trait DumpService[F[_]] {
  def dumpFiles(src: String, dest: String, excludes: List[String]): F[Unit]
}

object DumpService {
  def make[F[_]: MonadThrow: Files: Console](implicit reader: DirDumper[F], writer: FileWriter[F]): DumpService[F] =
    (src: String, dest: String, excludes: List[String]) => {
      val srcPath = Paths.get(src)
      for {
        view <- reader
          .dumpDirWithExcluded(srcPath)(excludes)
          .handleErrorWith(e =>
            for {
              _ <- Console[F]
                .println(
                  s"Unable to read content from directory $src: ${e.getMessage}\n${e.getStackTrace.mkString("\n")}",
                )
              d <- e.raiseError[F, DirView]
            } yield d,
          )

        _ <- writer.write(Paths.get(dest), getContent(view, srcPath)).handleErrorWith { e =>
          for {
            _ <- Console[F]
              .println(s"Unable to write content to file $dest: ${e.getMessage}\n${e.getStackTrace.mkString("\n")}")
            _ <- e.raiseError[F, Unit]
          } yield ()

        }
      } yield ()
    }

  private def getContent(dirView: DirView, rootPath: Path): String = {
    val tree = dirView.fileTree
    dirView.files.map(singleFileContent(_, rootPath)).mkString(s"$tree\n\n", "\n\n", "")
  }

  private val END_FILE = "----- EOF -----"
  private def singleFileContent(fileView: FileView, root: Path): String = {
    val header = s"## ${root.getParent.relativize(fileView.path)}"
    val content = fileView.err.fold(fileView.content) { e =>
      s"failed retrieve file content because error occurred:\n$e"
    }
    s"$header\n$content\n$END_FILE"
  }
}
