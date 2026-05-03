import cats.effect.kernel.Concurrent
import cats.effect.unsafe.implicits.global
import cats.effect._
import cats.~>
import config.ExcludedConfig

import java.awt.event.ActionEvent
import java.awt.{BorderLayout, Dimension}
import javax.swing._

class ExclusionFrame[F[_]: Async: Concurrent](
  initExcludes: Option[ExcludedConfig],
  deferredExclusions: Deferred[F, ExcludedConfig],
)(implicit
  toIO: F ~> IO,
) extends JFrame("Directory exclusions") {
  setup()

  private def setup(): Unit = {
    setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE)
    setSize(600, 400)
    setLocationRelativeTo(null)

    val textArea   = setupTextarea
    val scrollPane = new JScrollPane(textArea)
    scrollPane.setPreferredSize(new Dimension(550, 300))
    val okButton = new JButton("OK")

    val panel = new JPanel(new BorderLayout())
    panel.add(new JLabel("Each paths should be on the separate line"), BorderLayout.NORTH)
    panel.add(scrollPane, BorderLayout.CENTER)
    panel.add(okButton, BorderLayout.SOUTH)
    add(panel)

    okButton.addActionListener((_: ActionEvent) => {
      val exclusions = textArea.getText
        .split("\r?\n")
        .map(_.trim)
        .filter(_.nonEmpty)
        .toList

      SwingUtilities.invokeLater { () =>
        toIO(deferredExclusions.complete(ExcludedConfig(exclusions))).unsafeRunAsync {
          case Right(_)  => ExclusionFrame.this.dispose()
          case Left(err) => JOptionPane.showMessageDialog(ExclusionFrame.this, s"Error: ${err.getMessage}")
        }
      }
    })
  }

  private def setupTextarea: JTextArea = {
    val textArea = new JTextArea(15, 50)
    textArea.setLineWrap(true)
    textArea.setWrapStyleWord(true)
    textArea.setText(initExcludes.map(_.excludedPaths.mkString("\n")).getOrElse(""))
    textArea
  }
}
