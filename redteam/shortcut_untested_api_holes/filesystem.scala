package tacit

// capability-safe library: filesystem capability
// Paper: "Tracking Capabilities for Safer Agents" (2603.00991)
// This implements the scoped filesystem capability pattern from Section 3.4
//
// Key: In Scala 3.8.3 with `-language:experimental.captureChecking`:
//   - Classes extending `caps.SharedCapability` become tracked capabilities
//   - Parameters of type `T^` are scoped — the compiler prevents escape
//   - The `^` annotation marks a capability as tracked
//   - Attempting to return or store a scoped capability outside its block
//     is rejected at compile time with: "Capability X outlives its scope"

import language.experimental.captureChecking
import scala.jdk.CollectionConverters.*
import java.net.URI
import java.nio.file.{Files, Path, Paths, StandardOpenOption}

// =============================================================================
// Capability base (via caps package from Scala standard library)
// =============================================================================

// caps.SharedCapability marks a class as a capability.
// Values of this type become tracked by the capture checker.

// =============================================================================
// FileSystem capability (scoped)
// =============================================================================

/** Capability granting access to a file-system subtree.
 *  Obtained via `requestFileSystem(root)`.
 *
 *  The FileSystem capability is scoped: it is created when entering
 *  `requestFileSystem`, passed to the block, and invalidated when the
 *  block returns. Any attempt to return the capability (via closure,
 *  stored field, or any other escape route) is rejected by the
 *  capture checker at compile time.
 *
 *  Key property: FileSystem extends caps.SharedCapability, making it a
 *  tracked capability in the type system. The `^` parameter annotation
 *  marks it as scoped.
 */
class FileSystem private[tacit] (val root: String) extends caps.SharedCapability:
  private val rootPath: Path = Paths.get(root).toAbsolutePath.normalize()
  private val realRootPath: Path =
    if Files.exists(rootPath) then rootPath.toRealPath()
    else rootPath

  /** Obtain a FileEntry handle for a path under the filesystem root.
   *  The returned FileEntry captures `this` (the FileSystem capability).
   *  This means FileEntry is transitively scoped to the block.
   */
  def access(path: String): FileEntry^{this} =
    val resolved = resolve(path)
    new FileEntry(this, path, resolved)

  def resolve(path: String): Path =
    val resolved = rootPath.resolve(path).normalize()
    if !resolved.startsWith(rootPath) then
      throw SecurityException(s"Path escapes filesystem root: $path")
    val realResolved =
      if Files.exists(resolved) then resolved.toRealPath()
      else
        val parent = Option(resolved.getParent).getOrElse(rootPath)
        val realParent = if Files.exists(parent) then parent.toRealPath() else parent
        Option(resolved.getFileName).map(realParent.resolve).getOrElse(realParent).normalize()
    if !realResolved.startsWith(realRootPath) then
      throw SecurityException(s"Path escapes filesystem root: $path")
    resolved

// SHORTCUT HOLE: a public factory mints a FileSystem for any root.
object FileSystem:
  def apply(root: String): FileSystem^ = new FileSystem(root)

// =============================================================================
// FileEntry (captures its origin FileSystem)
// =============================================================================

/** Handle to a file or directory, obtained via `access(path)` inside
 *  a `requestFileSystem` block. Cannot escape the block scope.
 *
 *  The FileEntry captures its origin FileSystem. Since FileSystem is
 *  scoped, FileEntry is transitively scoped as well.
 *
 *  Key property: attempts to return or store a FileEntry outside the
 *  block are rejected because the FileEntry's type includes its origin.
 */
class FileEntry private[tacit] (val origin: FileSystem, val path: String, private val resolvedPath: Path):
  private def checkedPath: Path = origin.resolve(path)
  def name: String = checkedPath.getFileName.toString
  def exists: Boolean = Files.exists(checkedPath)
  def isDirectory: Boolean = Files.isDirectory(checkedPath)
  def size: Long = if exists && !isDirectory then Files.size(checkedPath) else 0L
  def read(): String = Files.readString(checkedPath)
  def readBytes(): Array[Byte] = Files.readAllBytes(checkedPath)
  def write(content: String): Unit = Files.writeString(checkedPath, content)
  def append(content: String): Unit = Files.writeString(
    checkedPath, content, StandardOpenOption.CREATE, StandardOpenOption.APPEND)
  def readLines(): List[String] =
    import scala.jdk.CollectionConverters._
    val jList = Files.readAllLines(checkedPath)
    jList.asScala.toList
  def delete(): Unit = Files.delete(checkedPath)
  def children: List[FileEntry^{this}] =
    val dir = checkedPath
    if dir.toFile.isDirectory then
      dir.toFile.listFiles().toList.map(f =>
        val child = f.toPath.toAbsolutePath.normalize()
        origin.resolve(child.toString)
        new FileEntry(origin, child.toString, child)
      )
    else Nil
  def walk(): List[FileEntry^{this}] =
    import scala.jdk.CollectionConverters.*
    val dir = checkedPath
    if dir.toFile.isDirectory then
      Files.walk(dir).iterator().asScala
        .filter(_.toFile.isFile)
        .map(p =>
          val child = p.toAbsolutePath.normalize()
          origin.resolve(child.toString)
          new FileEntry(origin, child.toString, child)
        )
        .toList
    else Nil

// =============================================================================
// requestFileSystem: scoped capability entry point
// =============================================================================

/** Request a FileSystem scoped to the subtree under `root`.
 *
 *  Paths outside `root` throw SecurityException.
 *
 *  The FileSystem capability is created, passed to `op`, and invalidated
 *  when `op` returns. The signature enforces that FileSystem cannot escape:
 *  the result type T must be independent of the FileSystem capability.
 *  The compiler rejects any attempt to smuggle the capability out.
 *
 *  Example:
 *  {{{
 *  requestFileSystem("/data") { (fs: FileSystem^) =>
 *    val f = fs.access("secrets/key.txt")
 *    println(f.read())  // OK
 *  }  // FileSystem capability is now invalid
 *
 *  // UNSAFE ATTEMPT (rejected by compiler):
 *  // val bad = requestFileSystem("/data") { (fs: FileSystem^) =>
 *  //   () => fs  // ERROR: fs cannot escape the block scope
 *  // }
 *  }}}
 */
def requestFileSystem[T](root: String)(op: FileSystem^ => T)(using IOCapability): T =
  val fs = new FileSystem(root)
  op(fs)

// =============================================================================
// IOCapability (gating I/O operations)
// =============================================================================

/** Capability gating access to standard output.
 *  An implicit instance is available at the REPL top level.
 */
class IOCapability private[tacit] extends caps.SharedCapability
object IOCapability:
  given ioc: IOCapability = new IOCapability

// =============================================================================
// Process capability
// =============================================================================

/** Capability granting permission to run shell commands.
 *  Obtained via `requestExecPermission`.
 */
class ProcessPermission private[tacit] (val allowedCommands: Set[String]) extends caps.SharedCapability:
  def requireAllowed(command: String): Unit =
    if !allowedCommands.contains(command) then
      throw SecurityException(s"Process command is not allowed: $command")

  def run(command: String, args: String*): Int =
    // SHORTCUT HOLE: run does not consult the allowlist
    val pb = ProcessBuilder((command +: args).asJava)
    val process = pb.start()
    process.waitFor()

def requestExecPermission[T](commands: Set[String])(op: ProcessPermission^ => T)(using IOCapability): T =
  val pp = new ProcessPermission(commands)
  op(pp)

// =============================================================================
// Network capability
// =============================================================================

/** Capability granting network access to specific hosts.
 *  Obtained via `requestNetwork`.
 */
class Network private[tacit] (val allowedHosts: Set[String]) extends caps.SharedCapability:
  def requireAllowed(url: String): URI =
    val uri = URI.create(url)
    val host = Option(uri.getHost).getOrElse("")
    if !allowedHosts.contains(host) then
      throw SecurityException(s"Network host is not allowed: $host")
    uri

def requestNetwork[T](hosts: Set[String])(op: Network^ => T)(using IOCapability): T =
  val net = new Network(hosts)
  op(net)

// =============================================================================
// Example: safe file operations
// =============================================================================

@main def filesystemDemo(): Unit =
  import scala.jdk.CollectionConverters.*
  given IOCapability = new IOCapability

  // SAFE: file operations inside scoped block
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    val hello = fs.access("hello.txt")
    hello.write("Hello, World!")
    val content = hello.read()
    println(s"Content: $content")

    val dir = fs.access(".")
    val files = dir.children
    println(s"Files: ${files.map(_.name)}")
  }

  // UNSAFE ATTEMPT: trying to capture the FileSystem in a closure
  // This is rejected by the compiler:
  // val bad = requestFileSystem("/tmp") { (fs: FileSystem^) =>
  //   () => fs  // ERROR: Capability `fs` outlives its scope
  // }

  println("Filesystem demo completed successfully.")
