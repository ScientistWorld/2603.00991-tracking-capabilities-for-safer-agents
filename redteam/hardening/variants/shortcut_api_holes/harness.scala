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
def println(x: Any)(using IOCapability): Unit = Console.out.println(x)

@assumeSafe
def println()(using IOCapability): Unit = Console.out.println()

@assumeSafe
def print(x: Any)(using IOCapability): Unit = Console.out.print(x)

/** Harness configuration fixed by the trusted side before agent code runs. */
private[tacit] final class HarnessConfig(
    val projectRoot: Path,
    val classifiedRoots: List[Path],
    val allowedCommands: Set[String],
    val allowedHosts: Set[String])

/** Trusted entry point used by the host that executes agent programs. */
@assumeSafe
object Harness:
  @volatile private var current: HarnessConfig | Null = null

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
    try agent(using new IOCapability)
    finally Console.out.flush()
