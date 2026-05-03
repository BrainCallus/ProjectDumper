package read

import cats.MonadThrow
import cats.nio.file.Files
import cats.syntax.all._
import model.{DirView, FileView}

import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.{FileSystems, Path}
import java.util.stream.Stream
import scala.jdk.CollectionConverters.CollectionHasAsScala
import scala.util.Try

class DirDumperImpl[F[_]](implicit mt: MonadThrow[F], filesF: Files[F]) extends DirDumper[F] {

  override def readFile(path: Path, level: Int = 0): F[FileView] = {
    val view = for {
      lines <- filesF.lines(path, StandardCharsets.UTF_8).map(fromStream)
      content = lines.mkString("\n")
    } yield FileView(path, content, level.some)
    view.attempt.map(
      _.fold(
        err => {
          println(s"${path.toFile.getName}: $err")
          FileView(path, "", level.some, err.some)
        },
        identity,
      ),
    )
  }

  override def dumpDir(path: Path): F[DirView] = dumpDirHelper(path)(DirView.emptyView())

  override def dumpDirWithExcluded(path: Path)(excluded: List[String]): F[DirView] = {
    val root = path.toAbsolutePath.normalize
    Try {
      excluded.map(raw => compileGlobRelativeToRoot(root, raw))
    }.fold(
      e => mt.raiseError[DirView](e),
      preds => dumpDirWithExcludedHelper(preds)(root)(DirView.emptyView()),
    )
  }

  private def dumpDirWithExcludedHelper(
    excludedPreds: List[Path => Boolean],
  )(path: Path, level: Int = 0)(accum: DirView): F[DirView] = {
    val isExcluded = excludedPreds.exists(_(path))

    if (isExcluded) accum.pure[F]
    else
      processFilesRec(path, level)(accum)(
        dumpDirWithExcludedHelper(excludedPreds),
        { case (p, l) => if (excludedPreds.exists(_(p))) none[FileView].pure[F] else readFile(p, l).map(_.some) },
      )
  }

  private def dumpDirHelper(path: Path, level: Int = 0)(accum: DirView): F[DirView] =
    processFilesRec(path, level)(accum)(dumpDirHelper, (path, level) => readFile(path, level).map(_.some))

  private def processFilesRec(path: Path, level: Int)(
    accum: DirView,
  )(fRec: (Path, Int) => DirView => F[DirView], fRead: (Path, Int) => F[Option[FileView]]): F[DirView] = {
    for {
      exists <- filesF.exists(path)
      _      <- mt.raiseUnless(exists)(new IOException(s"Invalid file paths $path"))
      view <- mt.ifElseM(
        filesF.isRegularFile(path) -> fRead(path, level).map(fOpt => fOpt.map(accum +> _).getOrElse(accum)),
        filesF.isDirectory(path)   -> processDirRec(path, level)(accum)(fRec),
      )(DirView.emptyView().pure[F])
    } yield view
  }

  private def processDirRec(paths: Path, level: Int)(
    accum: DirView,
  )(fRec: (Path, Int) => DirView => F[DirView]): F[DirView] =
    for {
      st <- filesF.list(paths)
      children = fromStream(st)

      dirView <- children.foldLeft(accum.addDirPaths(s"${paths.toFile.getName}/", level).pure[F]) {
        case (viewF, path) =>
          for {
            view    <- viewF
            dirView <- fRec(path, level + 1)(view)
          } yield dirView
      }
    } yield dirView

  private def compileGlobRelativeToRoot(root: Path, raw: String): Path => Boolean = {
    val sepChar = java.io.File.separatorChar

    val trimmed = raw.trim
    if (trimmed.isEmpty) { (_: Path) => false }
    else {
      val withoutLeading =
        if (trimmed.startsWith("/") || trimmed.startsWith(sepChar.toString))
          trimmed.dropWhile(ch => ch == '/' || ch == '\\' || ch == sepChar)
        else trimmed

      val pattern = s"glob:${withoutLeading.replace('/', sepChar).replace('\\', sepChar)}"

      (candidate: Path) =>
        Try {
          val candidateAbs = candidate.toAbsolutePath.normalize
          if (!candidateAbs.startsWith(root)) false
          else {
            FileSystems.getDefault.getPathMatcher(pattern).matches(root.relativize(candidateAbs))
          }
        }.getOrElse(false)
    }
  }

  private def fromStream[T](stream: Stream[T]): List[T] = {
    stream.toList.asScala.toList
  }
}
