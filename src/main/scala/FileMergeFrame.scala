import cats.effect.{Async, Deferred, IO}

import java.awt.{BorderLayout, Component, GridBagConstraints, GridBagLayout, Insets}
import java.awt.event.{ActionEvent, ActionListener}
import java.nio.file.Path
import cats.effect.unsafe.implicits.global
import cats.~>
import config.PathsSettings

import java.io.File
import javax.swing.{
  JButton,
  JFileChooser,
  JFrame,
  JLabel,
  JOptionPane,
  JPanel,
  JTextField,
  SwingUtilities,
  WindowConstants,
}

class FileMergeFrame[F[_]: Async](initialSettings: Option[PathsSettings], deferred: Deferred[F, PathsSettings])(implicit
  toIO: F ~> IO,
) extends JFrame("File merge settings") {

  private val initSrcDir: File =
    initialSettings.map(_.sourceDir.toFile).getOrElse(new File(System.getProperty("user.home")))
  private val initDestDir: File =
    initialSettings.map(_.destDir.toFile).getOrElse(new File(System.getProperty("user.home")))

  setup()

  private def setup(): Unit = {
    setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE)
    setSize(600, 250)
    setLocationRelativeTo(null)

    val sourceField: JTextField   = defaultTextField(initSrcDir.toPath.toString)
    val destField: JTextField     = defaultTextField(initDestDir.toPath.toString)
    val fileNameField: JTextField = defaultTextField(initialSettings.map(_.fileName).getOrElse(""))

    val sourceButton: JButton  = selectDirBtn
    val destButton: JButton    = selectDirBtn
    val executeButton: JButton = new JButton("Dump")

    val panel: JPanel           = new JPanel(new GridBagLayout())
    val gbc: GridBagConstraints = new GridBagConstraints()
    gbc.insets = new Insets(5, 5, 5, 5)
    gbc.fill = GridBagConstraints.HORIZONTAL

    gbc.gridx = 0
    gbc.gridy = 0
    panel.add(new JLabel("Source directory:"), gbc)
    gbc.gridx = 1
    panel.add(sourceField, gbc)
    gbc.gridx = 2
    panel.add(sourceButton, gbc)

    gbc.gridx = 0
    gbc.gridy = 1
    panel.add(new JLabel("Destination directory:"), gbc)
    gbc.gridx = 1
    panel.add(destField, gbc)
    gbc.gridx = 2
    panel.add(destButton, gbc)

    gbc.gridx = 0
    gbc.gridy = 2
    panel.add(new JLabel("Destination file:"), gbc)
    gbc.gridx = 1
    gbc.gridwidth = 2
    panel.add(fileNameField, gbc)
    gbc.gridwidth = 1

    gbc.gridx = 1
    gbc.gridy = 3
    panel.add(executeButton, gbc)

    add(panel, BorderLayout.CENTER)

    sourceButton.addActionListener(chooseDirListener(sourceField, initSrcDir))

    destButton.addActionListener(chooseDirListener(destField, initDestDir))

    executeButton.addActionListener((_: ActionEvent) => {
      def extractText(field: JTextField): Option[String] =
        Option(field.getText).map(_.trim).filter(_.nonEmpty)

      val act = for {
        sourceText <- extractText(sourceField)
        destText   <- extractText(destField)
        fileName   <- extractText(fileNameField)
        sourcePath = Path.of(sourceText)
        destPath   = Path.of(destText)
      } yield SwingUtilities.invokeLater { () =>
        toIO(deferred.complete(PathsSettings(sourcePath, destPath, fileName))).unsafeRunAsync {
          case Right(_)  => FileMergeFrame.this.dispose()
          case Left(err) => JOptionPane.showMessageDialog(FileMergeFrame.this, s"Error: ${err.getMessage}")
        }
      }

      act.getOrElse(
        JOptionPane.showMessageDialog(
          FileMergeFrame.this,
          "Some parameters are missed",
          "Error",
          JOptionPane.ERROR_MESSAGE,
        ),
      )
    })
  }

  private def defaultTextField(text: String): JTextField = {
    val f = new JTextField(30)
    f.setText(text)
    f
  }

  private def selectDirBtn: JButton = new JButton("select")

  private def chooseDirListener(field: JTextField, initDir: File): ActionListener =
    (_: ActionEvent) =>
      SwingUtilities.invokeLater { () =>
        chooseDirectoryDialog(FileMergeFrame.this, initDir).unsafeRunAsync {
          case Right(maybePath) =>
            maybePath.foreach(path => field.setText(path.toString))
          case Left(err) =>
            JOptionPane.showMessageDialog(FileMergeFrame.this, s"Error: ${err.getMessage}")
        }
      }

  private def chooseDirectoryDialog(parent: Component, initDir: File): IO[Option[Path]] = IO.blocking {
    val chooser = new JFileChooser()
    chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY)
    chooser.setAcceptAllFileFilterUsed(false)
    chooser.setCurrentDirectory(initDir)
    val result = chooser.showOpenDialog(parent)
    result match {
      case JFileChooser.APPROVE_OPTION => Some(Path.of(chooser.getSelectedFile.getAbsolutePath))
      case JFileChooser.CANCEL_OPTION | JFileChooser.ERROR_OPTION => None
    }
  }
}
