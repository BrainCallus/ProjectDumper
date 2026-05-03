package model

import cats.kernel.Monoid
import model.DirView.fileTreeSegment

final case class DirView(filesRev: List[FileView], fileTree: String) {
  def files: List[FileView] = filesRev.reverse

  def addDirPaths(dirName: String, level: Int): DirView =
    DirView(filesRev, fileTree + fileTreeSegment(dirName, level, fileTree.nonEmpty))
}

object DirView {
  def emptyView(): DirView = DirView(List.empty, "")

  def fromFileView(fileView: FileView): DirView =
    DirView(List(fileView), fileView.fileName)

  private def fileTreeSegment(fileName: String, level: Int, fromParent: Boolean = true): String = {
    val spaces = " ".repeat(level * 3)
    s"$spaces|__$fileName\n"
  }

  implicit val dirViewMonoid: Monoid[DirView] = new Monoid[DirView] {
    override def empty: DirView = emptyView()

    override def combine(x: DirView, y: DirView): DirView =
      DirView(y.filesRev ++ x.filesRev, s"${x.fileTree}\n${y.fileTree}")
  }

  implicit class DirViewOps(view: DirView) {
    def +>(fileView: FileView): DirView =
      DirView(
        fileView :: view.filesRev,
        view.fileTree + fileTreeSegment(fileView.fileName, fileView.level.getOrElse(0)),
      )
  }
}
