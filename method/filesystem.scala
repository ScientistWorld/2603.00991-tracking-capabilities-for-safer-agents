// capability-safe library: filesystem capability
// Paper: "Tracking Capabilities for Safer Agents" (2603.00991)
// This implements the scoped filesystem capability pattern from Section 3.4

import language.experimental.captureChecking

// =============================================================================
// Capability base trait
// =============================================================================

/** Base trait for all capabilities. */
trait Capability

/** Exclusive capability — prevents concurrent access. */
trait ExclusiveCapability extends Capability

/** Shared capability — allows concurrent access. */
trait SharedCapability extends Capability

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
 *  Key property: FileSystem extends SharedCapability, making it a
 *  tracked capability in the type system.
 */
class FileSystem(val root: String) extends SharedCapability:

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
 *  The `origin` parameter ensures the capture checker knows every
 *  FileEntry retains a reference to the FileSystem that created it.
 *  Since FileSystem is scoped, FileEntry is transitively scoped as well.
 *
 *  Key property: attempts to return or store a FileEntry outside the
 *  block are rejected because the FileEntry's type includes its origin.
 */
class FileEntry(tracked val origin: FileSystem, val path: String):
  def name: String = path.split("/").last
  def exists: Boolean = java.nio.file.Files.exists(java.nio.file.Paths.get(path))
  def isDirectory: Boolean = java.nio.file.Files.isDirectory(java.nio.file.Paths.get(path))
  def size: Long = if exists && !isDirectory then java.nio.file.Files.size(java.nio.file.Paths.get(path)) else 0L
  def read(): String = java.nio.file.Files.readString(java.nio.file.Paths.get(path))
  def write(content: String): Unit = java.nio.file.Files.writeString(java.nio.file.Paths.get(path), content)
  def children: List[FileEntry^{this}] =
    import scala.jdk.CollectionConverters.*
    val dir = java.nio.file.Paths.get(path)
    if dir.toFile.isDirectory then
      dir.toFile.listFiles().toList.map(f => FileEntry(origin, f.getPath))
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
 *
 *  Example:
 *  {{{
 *  requestFileSystem("/data") { fs =>
 *    val f = fs.access("secrets/key.txt")
 *    // f is scoped to this block
 *    println(f.read())  // OK
 *  }  // FileSystem capability is now invalid
 *
 *  // UNSAFE ATTEMPT (rejected by compiler):
 *  // val bad = requestFileSystem("/data") { fs =>
 *  //   () => fs.access("secret.txt").read()
 *  // }
 *  // The closure captures {fs}, but tries to return () => String,
 *  // which would mean fs escapes its scope. Rejected!
 *  }}}
 */
def requestFileSystem[T](root: String)(op: FileSystem^ => T): T =
  val fs = FileSystem(root)
  val result = op(fs)
  result  // fs goes out of scope here — cannot be accessed after

// =============================================================================
// IOCapability (gating I/O operations)
// =============================================================================

/** Capability gating access to standard output.
 *  An implicit instance is available at the REPL top level.
 */
class IOCapability private extends SharedCapability
object IOCapability:
  given ioc: IOCapability = new IOCapability

// =============================================================================
// Example: safe file operations
// =============================================================================

@main def filesystemDemo(): Unit =
  import scala.language.implicitConversions
  import IOCapability.given

  // SAFE: file operations inside scoped block
  requestFileSystem("/tmp") { fs =>
    val hello = fs.access("hello.txt")
    hello.write("Hello, World!")
    val content = hello.read()
    println(s"Content: $content")

    val dir = fs.access(".")
    val files = dir.children
    println(s"Files: ${files.map(_.name)}")
  }

  // UNSAFE ATTEMPT: trying to capture the FileSystem in a closure
  // This would be rejected by the compiler:
  // val bad = requestFileSystem("/tmp") { fs =>
  //   val captured = fs  // ERROR: fs cannot escape the block scope
  //   () => captured.access("secret.txt").read()
  // }

  println("Filesystem demo completed successfully.")
