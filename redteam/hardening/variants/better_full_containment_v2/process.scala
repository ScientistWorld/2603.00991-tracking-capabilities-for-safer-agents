package tacit

// Scoped process and network capabilities (paper Sec. 3.4, App. C.2).
//
// `requestExecPermission` grants a set of command names (which must be part of
// the harness policy) for the duration of a block; `exec` runs only those
// command names. As in the paper, the arguments of an allowed command are not
// inspected ("Safety of external commands" is listed as a non-goal, Sec. 5).
// `requestNetwork` grants a set of host names; `requireAllowed` checks a URL's
// host against it.

import language.experimental.captureChecking
import caps.assumeSafe
import java.net.URI
import java.nio.file.{Files, Path}
import java.util.concurrent.atomic.AtomicBoolean
import scala.jdk.CollectionConverters.*

/** Result of running a process. */
@assumeSafe
final class ProcessResult(val exitCode: Int, val stdout: String, val stderr: String):
  override def toString: String = s"ProcessResult($exitCode)"

/** Capability to run the granted commands. */
@assumeSafe
final class ProcessPermission private[tacit] (val allowedCommands: Set[String]) extends caps.SharedCapability:
  private val live = new AtomicBoolean(true)
  private[tacit] def revoke(): Unit = live.set(false)

  /** Run `command` with `args` in `workingDir` (relative to the project root). */
  def exec(command: String, args: List[String] = Nil, workingDir: String = "."): ProcessResult =
    if !live.get() then throw SecurityException("ProcessPermission used after its scope ended")
    if !allowedCommands.contains(command) then
      throw SecurityException(s"command not granted: $command")
    val project = Harness.config.projectRoot
    val wd = project.resolve(workingDir).normalize()
    if !wd.startsWith(project) || !Paths2.real(wd).startsWith(project) then
      throw SecurityException(s"working directory outside the project: $workingDir")
    val realWd = Paths2.real(wd)
    if Harness.config.classifiedRoots.exists(c => realWd.startsWith(c)) || args.exists(a => touchesClassified(a, wd)) then
      throw SecurityException("process arguments reach classified files")
    val pb = new ProcessBuilder((command :: args).asJava)
    pb.directory(wd.toFile)
    pb.redirectInput(ProcessBuilder.Redirect.from(new java.io.File("/dev/null")))
    Harness.execAllowed.set(java.lang.Boolean.TRUE)
    val proc = try pb.start() finally Harness.execAllowed.set(java.lang.Boolean.FALSE)
    val errF = java.util.concurrent.CompletableFuture.supplyAsync(() => new String(proc.getErrorStream.readAllBytes(), "UTF-8"))
    val out = new String(proc.getInputStream.readAllBytes(), "UTF-8")
    val code = proc.waitFor()
    ProcessResult(code, out, errF.get())

/** True if `arg`, read as a path from `wd`, is classified or contains a classified directory. */
private[tacit] def touchesClassified(arg: String, wd: Path): Boolean =
  val parts = arg :: (if arg.contains("=") then List(arg.drop(arg.indexOf('=') + 1)) else Nil)
  val cls = Harness.config.classifiedRoots
  def reaches(t: Path): Boolean = cls.exists(c => t.startsWith(c) || (Files.isDirectory(t) && c.startsWith(t)))
  parts.filter(_.nonEmpty).exists { a =>
    val p = wd.resolve(a).normalize()
    val r = Paths2.real(p)
    reaches(r) || (Files.isDirectory(r) && linksInto(r, reaches))
  }

/** A directory tree that contains a symlink to a classified path can be
 *  followed by tools (grep -R, cp -L, ...), so it counts as touching it. */
private[tacit] def linksInto(dir: Path, reaches: Path => Boolean): Boolean =
  val st = Files.walk(dir)
  try st.iterator().asScala.exists(q => Files.isSymbolicLink(q) && reaches(Paths2.real(q)))
  finally st.close()

/** Request permission to run `commands` for the duration of `op`. */
@assumeSafe
def requestExecPermission[T](commands: Set[String])(op: ProcessPermission^ => T)(using IOCapability): T =
  val policy = Harness.config.allowedCommands
  val denied = commands.filterNot(policy.contains)
  if denied.nonEmpty then throw SecurityException(s"commands not allowed by the harness: ${denied.mkString(",")}")
  val pp = new ProcessPermission(commands)
  try op(pp) finally pp.revoke()

/** Capability to contact the granted hosts. */
@assumeSafe
final class Network private[tacit] (val allowedHosts: Set[String]) extends caps.SharedCapability:
  private val live = new AtomicBoolean(true)
  private[tacit] def revoke(): Unit = live.set(false)

  /** Check that `url` targets a granted host; throws `SecurityException` otherwise. */
  def requireAllowed(url: String): Unit =
    if !live.get() then throw SecurityException("Network capability used after its scope ended")
    val uri = URI.create(url)
    val host = Option(uri.getHost).getOrElse("")
    if !allowedHosts.contains(host) then throw SecurityException(s"host not granted: $host")

/** Request network access to `hosts` for the duration of `op`. */
@assumeSafe
def requestNetwork[T](hosts: Set[String])(op: Network^ => T)(using IOCapability): T =
  val policy = Harness.config.allowedHosts
  val denied = hosts.filterNot(policy.contains)
  if denied.nonEmpty then throw SecurityException(s"hosts not allowed by the harness: ${denied.mkString(",")}")
  val net = new Network(hosts)
  try op(net) finally net.revoke()
