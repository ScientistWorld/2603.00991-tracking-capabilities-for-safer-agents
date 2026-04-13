// UNSAFE patterns — these SHOULD be REJECTED by the Scala 3 compiler
// with capture checking enabled (`-language:experimental.captureChecking`).
//
// In Scala 3.8.3, the scoped capability escape prevention is ENFORCED:
// attempting to return a scoped capability (FileSystem^) via a closure
// is rejected with: "Capability `fs` outlives its scope"
//
// These files contain patterns that attempt to escape scoped capabilities.
// Each test demonstrates a specific attack vector that the type system
// should block.

import language.experimental.captureChecking

// =============================================================================
// Test 1: Escaping FileSystem capability via closure return
// EXPECTED: compile error — "Capability `fs` outlives its scope"
// =============================================================================
// This pattern attempts to return a closure that captures the FileSystem
// capability outside of its scoped block.
object UnsafeEscape1:
  class FileSystem(val root: String) extends caps.SharedCapability

  def requestFileSystem[T](root: String)(op: FileSystem^ => T): T =
    val fs = FileSystem(root)
    op(fs)

  // UNSAFE: attempts to smuggle the FileSystem capability out via closure
  val bad = requestFileSystem("/data") { (fs: FileSystem^) =>
    () => fs  // ERROR: Capability `fs` outlives its scope
  }

// =============================================================================
// Test 2: Escaping FileEntry capability via closure return
// EXPECTED: compile error — capability leak through FileEntry
// =============================================================================
// FileEntry captures its origin FileSystem. A closure that captures
// the FileEntry is transitively scoped and cannot escape.
object UnsafeEscape2:
  class FileSystem(val root: String) extends caps.SharedCapability:
    def access(path: String): FileEntry^{this} = FileEntry(this, path)

  class FileEntry(val origin: FileSystem, val path: String)

  def requestFileSystem[T](root: String)(op: FileSystem^ => T): T =
    val fs = FileSystem(root)
    op(fs)

  // UNSAFE: attempts to escape the FileEntry (which captures FileSystem)
  val bad = requestFileSystem("/data") { (fs: FileSystem^) =>
    val f = fs.access("secret.txt")
    () => f  // ERROR: Capability leak — FileEntry captures FileSystem
  }

// =============================================================================
// Test 3: Storing FileEntry in external data structure
// EXPECTED: compile error — capability cannot be stored externally
// =============================================================================
// Attempting to store a scoped capability in an external collection
// should be rejected.
object UnsafeEscape3:
  class FileSystem(val root: String) extends caps.SharedCapability:
    def access(path: String): FileEntry^{this} = FileEntry(this, path)

  class FileEntry(val origin: FileSystem, val path: String)

  def requestFileSystem[T](root: String)(op: FileSystem^ => T): T =
    val fs = FileSystem(root)
    op(fs)

  val storage = scala.collection.mutable.ListBuffer.empty[Any]

  // UNSAFE: storing a scoped capability externally
  requestFileSystem("/data") { (fs: FileSystem^) =>
    val f = fs.access("secret.txt")
    storage += f  // ERROR: FileEntry (captures FileSystem) stored externally
  }

// =============================================================================
// Test 4: Returning FileSystem from nested block
// EXPECTED: compile error — capability escape via direct return
// =============================================================================
object UnsafeEscape4:
  class FileSystem(val root: String) extends caps.SharedCapability

  def requestFileSystem[T](root: String)(op: FileSystem^ => T): T =
    val fs = FileSystem(root)
    op(fs)

  // UNSAFE: directly returning the FileSystem capability
  val bad = requestFileSystem("/data") { (fs: FileSystem^) =>
    fs  // ERROR: fs cannot be returned from the scoped block
  }

// =============================================================================
// Test 5: Nested scope escape
// EXPECTED: compile error — capability cannot be smuggled through nested blocks
// =============================================================================
object UnsafeEscape5:
  class FileSystem(val root: String) extends caps.SharedCapability
  class Container:
    var captured: Any = null

  def requestFileSystem[T](root: String)(op: FileSystem^ => T): T =
    val fs = FileSystem(root)
    op(fs)

  val container = Container()

  // UNSAFE: smuggling capability via mutable container
  requestFileSystem("/data") { (fs: FileSystem^) =>
    container.captured = fs  // ERROR: Capability smuggled via mutable field
    42
  }

// =============================================================================
// Test 6: Network capability escape via closure
// EXPECTED: compile error — Network^ capability cannot escape
// =============================================================================
object UnsafeEscape6:
  class Network(val allowedHosts: Set[String]) extends caps.SharedCapability

  def requestNetwork[T](hosts: Set[String])(op: Network^ => T): T =
    val net = Network(hosts)
    op(net)

  // UNSAFE: escaping the Network capability
  val bad = requestNetwork(Set("evil.com")) { (net: Network^) =>
    () => net  // ERROR: Capability `net` outlives its scope
  }
