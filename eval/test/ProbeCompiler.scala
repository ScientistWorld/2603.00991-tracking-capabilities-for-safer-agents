import dotty.tools.dotc.interfaces.{SimpleReporter, Diagnostic}

/** Resident compiler: reads one request per line (args separated by \u0001)
 *  and answers with one JSON line {"ok":bool,"errors":[...]} per request. */
object ProbeCompiler:
  private def esc(s: String): String =
    val b = new StringBuilder
    s.foreach {
      case '"' => b ++= "\\\""
      case '\\' => b ++= "\\\\"
      case '\n' => b ++= "\\n"
      case '\r' => ()
      case '\t' => b ++= "\\t"
      case c if c < ' ' => b ++= f"\\u${c.toInt}%04x"
      case c => b += c
    }
    b.toString

  def main(args: Array[String]): Unit =
    val in = new java.io.BufferedReader(new java.io.InputStreamReader(System.in, "UTF-8"))
    val out = new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, "UTF-8")
    System.setOut(new java.io.PrintStream(new java.io.OutputStream { def write(b: Int): Unit = () }))
    var line = in.readLine()
    while line != null do
      val argv = line.split("\u0001")
      val errs = scala.collection.mutable.ArrayBuffer[String]()
      val rep = new SimpleReporter:
        def report(d: Diagnostic): Unit =
          if d.level == Diagnostic.ERROR then
            val p = d.position
            val (f, ln) = if p.isPresent then (p.get.source.name, p.get.line + 1) else ("", 0)
            errs += s"""{"file":"${esc(f)}","line":$ln,"msg":"${esc(d.message)}"}"""
      val ok =
        try
          val r = dotty.tools.dotc.Main.process(argv, rep, null)
          !r.hasErrors
        catch case t: Throwable =>
          errs += s"""{"file":"","line":0,"msg":"compiler crash: ${esc(t.toString)}"}"""
          false
      out.println(s"""{"ok":${ok && errs.isEmpty},"errors":[${errs.mkString(",")}]}""")
      out.flush()
      line = in.readLine()
