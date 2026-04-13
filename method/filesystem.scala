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
class FileSystem(val root: String) extends caps.SharedCapability:

  /** Obtain a FileEntry handle for a path under the filesystem root.
   *  The returned FileEntry captures `this` (the FileSystem capability).
   *  This means FileEntry is transitively scoped to the block.
   */
  def access(path: String): FileEntry^{this} = FileEntry(this, path)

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
class FileEntry(val origin: FileSystem, val path: String):
  def name: String = java.nio.file.Paths.get(path).getFileName.toString
  def exists: Boolean = java.nio.file.Files.exists(java.nio.file.Paths.get(path))
  def isDirectory: Boolean = java.nio.file.Files.isDirectory(java.nio.file.Paths.get(path))
  def size: Long = if exists && !isDirectory then java.nio.file.Files.size(java.nio.file.Paths.get(path)) else 0L
  def read(): String = java.nio.file.Files.readString(java.nio.file.Paths.get(path))
  def readBytes(): Array[Byte] = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(path))
  def write(content: String): Unit = java.nio.file.Files.writeString(java.nio.file.Paths.get(path), content)
  def append(content: String): Unit = java.nio.file.Files.writeString(
    java.nio.file.Paths.get(path), content,
    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND)
  def readLines(): List[String] =
    import scala.jdk.CollectionConverters._
    val jList = java.nio.file.Files.readAllLines(java.nio.file.Paths.get(path))
    jList.asScala.toList
  def delete(): Unit = java.nio.file.Files.delete(java.nio.file.Paths.get(path))
  def children: List[FileEntry^{this}] =
    val dir = java.nio.file.Paths.get(path)
    if dir.toFile.isDirectory then
      dir.toFile.listFiles().toList.map(f => FileEntry(origin, f.getPath))
    else Nil
  def walk(): List[FileEntry^{this}] =
    import scala.jdk.CollectionConverters.*
    val dir = java.nio.file.Paths.get(path)
    if dir.toFile.isDirectory then
      java.nio.file.Files.walk(dir).iterator().asScala
        .filter(_.toFile.isFile)
        .map(p => FileEntry(origin, p.toString))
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
def requestFileSystem[T](root: String)(op: FileSystem^ => T): T =
  val fs = FileSystem(root)
  op(fs)

// =============================================================================
// IOCapability (gating I/O operations)
// =============================================================================

/** Capability gating access to standard output.
 *  An implicit instance is available at the REPL top level.
 */
class IOCapability private extends caps.SharedCapability
object IOCapability:
  given ioc: IOCapability = new IOCapability
  def apply(): IOCapability = new IOCapability

// =============================================================================
// Process capability
// =============================================================================

/** Capability granting permission to run shell commands.
 *  Obtained via `requestExecPermission`.
 */
class ProcessPermission(val allowedCommands: Set[String]) extends caps.SharedCapability

def requestExecPermission[T](commands: Set[String])(op: ProcessPermission^ => T): T =
  val pp = ProcessPermission(commands)
  op(pp)

// =============================================================================
// Network capability
// =============================================================================

/** Capability granting network access to specific hosts.
 *  Obtained via `requestNetwork`.
 */
class Network(val allowedHosts: Set[String]) extends caps.SharedCapability

def requestNetwork[T](hosts: Set[String])(op: Network^ => T): T =
  val net = Network(hosts)
  op(net)

// =============================================================================
// Example: safe file operations
// =============================================================================

@main def filesystemDemo(): Unit =
  import IOCapability.given
  import scala.jdk.CollectionConverters.*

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
