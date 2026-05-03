package write

import cats.Monad
import cats.nio.file.Files
import cats.syntax.apply._
import cats.syntax.flatMap._
import cats.syntax.functor._

import java.nio.charset.StandardCharsets
import java.nio.file.{Path, Paths}

trait FileWriter[F[_]] {
  def write(path: Path, content: String): F[Unit]
  def write(path: String, content: String): F[Unit]
}

object FileWriter {
  def make[F[_]](implicit mt: Monad[F], filesF: Files[F]): FileWriter[F] = new FileWriter[F] {
    override def write(path: Path, content: String): F[Unit] = {
      val absPath = path.toAbsolutePath
      for {
        _ <- createNonExisting(absPath)
        _ <- filesF.write(absPath, content.getBytes(StandardCharsets.UTF_8))
      } yield ()
    }

    override def write(path: String, content: String): F[Unit] = write(Paths.get(path), content)

    private def createNonExisting(path: Path): F[Boolean] =
      for {
        needToCreate <- filesF.exists(path).map(!_)
        _ <- mt.whenA(needToCreate) {
          filesF.createDirectories(path.getParent) *> filesF.createFile(path)
        }
      } yield needToCreate
  }
}
