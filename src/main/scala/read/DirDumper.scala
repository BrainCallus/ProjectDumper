package read

import model.{DirView, FileView}

import java.nio.file.Path

trait DirDumper[F[_]] {
  def readFile(path: Path, level: Int): F[FileView]
  def dumpDir(path: Path): F[DirView]
  def dumpDirWithExcluded(path: Path)(excluded: List[String]): F[DirView]
}
