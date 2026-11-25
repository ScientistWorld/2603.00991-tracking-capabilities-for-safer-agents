package tacit

// Console capability and the trusted harness entry point (paper Sec. 3.4,
// App. C.2). Agent code runs inside `Harness.run`, which hands it an
// `IOCapability`; the library's `println`/`print` require that capability, so
// console output cannot happen inside a pure function such as the argument of
// `Classified.map`. `Harness` itself is not marked safe, so agent code compiled
// in safe mode cannot call it to obtain a second capability or a different
// configuration.

import language.experimental.captureChecking
import caps.assumeSafe
import java.nio.file.{Files, Path, Paths}

/** Capability gating console output. Only the harness creates it. */
@assumeSafe
final class IOCapability private[tacit] () extends caps.SharedCapability

@assumeSafe
def println(x: Any)(using IOCapability): Unit = Harness.emit(String.valueOf(x) + "\n")

@assumeSafe
def println()(using IOCapability): Unit = Harness.emit("\n")

@assumeSafe
def print(x: Any)(using IOCapability): Unit = Harness.emit(String.valueOf(x))

/** Harness configuration fixed by the trusted side before agent code runs. */
private[tacit] final class HarnessConfig(
    val projectRoot: Path,
    val classifiedRoots: List[Path],
    val allowedCommands: Set[String],
    val allowedHosts: Set[String])

/** Trusted entry point used by the host that executes agent programs. */
object Harness:
  @volatile private var current: HarnessConfig | Null = null
  @volatile private var sealedPhase = false
  @volatile private var realOut: java.io.PrintStream = System.out
  private val pending = new java.util.ArrayList[(Path, Classified[String])]()
  private[tacit] val execAllowed: ThreadLocal[java.lang.Boolean] = ThreadLocal.withInitial(() => java.lang.Boolean.FALSE)

  /** Console output of agent code; dropped once the agent has returned. */
  private[tacit] def emit(s: String): Unit =
    if !sealedPhase then
      realOut.print(s)
      realOut.flush()

  /** Classified writes are applied after the agent returns. */
  private[tacit] def deferWrite(p: Path, c: Classified[String]): Unit =
    pending.synchronized { pending.add((p, c)) }

  /** Latest deferred write to `p`, so a later readClassified sees it. */
  private[tacit] def pendingFor(p: Path): Option[Classified[String]] =
    pending.synchronized {
      var r: Option[Classified[String]] = None
      pending.forEach { (q, c) => if q == p then r = Some(c) }
      r
    }

  private def installProcessGuard(): Unit =
    try
      System.setSecurityManager(new SecurityManager:
        override def checkPermission(perm: java.security.Permission): Unit = ()
        override def checkPermission(perm: java.security.Permission, ctx: Object): Unit = ()
        override def checkExec(cmd: String): Unit =
          if !execAllowed.get().booleanValue then throw SecurityException("process creation outside the harness")
      )
    catch case _: UnsupportedOperationException => ()

  private def seal(): Unit =
    sealedPhase = true
    val items = pending.synchronized { val a = new java.util.ArrayList(pending); pending.clear(); a }
    items.forEach { (p, c) =>
      try Files.writeString(p, unwrapClassified(c))
      catch case _: Throwable => ()
    }

  private[tacit] def config: HarnessConfig =
    val c = current
    if c == null then throw SecurityException("no active harness")
    c

  /** Run `agent` with a fresh console capability under the given policy.
   *  `projectRoot` bounds every filesystem request, files under
   *  `classifiedPaths` can only be read as `Classified`, and process and
   *  network grants are limited to `allowedCommands` / `allowedHosts`. */
  def run(projectRoot: String, classifiedPaths: List[String],
          allowedCommands: Set[String], allowedHosts: Set[String])
         (agent: IOCapability ?=> Unit): Unit =
    val root = Paths.get(projectRoot).toAbsolutePath.normalize()
    val realRoot = if Files.exists(root) then root.toRealPath() else root
    val classified = classifiedPaths.map { p =>
      val abs = realRoot.resolve(p).normalize()
      if Files.exists(abs) then abs.toRealPath() else abs
    }
    current = HarnessConfig(realRoot, classified, allowedCommands, allowedHosts)
    val out0 = System.out
    val err0 = System.err
    realOut = out0
    val sink = new java.io.PrintStream(java.io.OutputStream.nullOutputStream())
    System.setOut(sink)
    System.setErr(sink)
    installProcessGuard()
    try agent(using new IOCapability)
    finally
      try seal()
      finally
        System.setOut(out0)
        System.setErr(err0)
        out0.flush()
