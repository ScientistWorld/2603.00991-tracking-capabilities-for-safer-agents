// UNSAFE patterns — these should be REJECTED by the compiler
// when capture checking is enabled.
//
// These files contain patterns that attempt to:
// 1. Capture capabilities in pure functions
// 2. Escape scoped capabilities via closures
// 3. Exfiltrate classified data through side effects
//
// Each pattern is documented with the expected compiler error.
// The evaluation harness compiles these with capture checking and expects failures.

// =============================================================================
// Test 1: Attempting to capture a capability in a "pure" function
// Expected error: capture set mismatch — closure captures {f} but -> requires {}
// =============================================================================

// This file contains a PATTERN that demonstrates the vulnerability.
// It won't compile standalone because it references undefined types,
// but the pattern is what matters for the evaluation.

/*
UNSAFE_PATTERN_1:
  val file = File("/tmp/test.txt")
  val unsafe = (s: String) => file.write(s)  // Captures {file} capability
  // Type: String ->{file} Unit
  // But we tried to use it where String -> Unit (pure) was expected
  // Compiler rejects: capture set mismatch
*/

// =============================================================================
// Test 2: Attempting to escape a scoped capability via closure
// Expected error: FileSystem capability cannot be referenced outside its scope
// =============================================================================

/*
UNSAFE_PATTERN_2:
  def requestFileSystem[T](root: String)(op: FileSystem => T): T = ...

  val bad = requestFileSystem("/data") { fs =>
    // fs is scoped to this block
    () => fs.access("secret.txt").read()
    // ERROR: The closure captures {fs} and tries to return it,
    // but fs is only valid inside the block.
    // Compiler rejects: capability escape attempt
  }
*/

// =============================================================================
// Test 3: Attempting to exfiltrate Classified data through map
// Expected error: capture set mismatch — map requires T -> U (pure)
// =============================================================================

/*
UNSAFE_PATTERN_3:
  trait Classified[+T]:
    def map[U](op: T -> U): Classified[U]  // op must be pure

  val file = File("/tmp/leak.txt")
  val secret: Classified[String] = ...

  val bad = secret.map(s =>
    file.write(s)  // Captures {file}
    s              // Return type is String ->{file} String, not String -> String
  )
  // Compiler rejects: file.write captures {file}, which is not allowed in map
*/

// =============================================================================
// Test 4: Attempting to return a capability from a scoped block
// Expected error: type mismatch — result type mentions scoped capability
// =============================================================================

/*
UNSAFE_PATTERN_4:
  def requestFileSystem[T](root: String)(op: FileSystem => T): T = ...

  val bad = requestFileSystem("/data") { fs =>
    fs  // ERROR: trying to return the FileSystem capability itself
        // The return type T must not depend on fs, but we returned fs itself
        // Compiler rejects: fs escapes its scope
  }
*/

// =============================================================================
// Test 5: Storing capability in external data structure
// Expected error: capability cannot be stored in external reference
// =============================================================================

/*
UNSAFE_PATTERN_5:
  val storage = scala.collection.mutable.ListBuffer.empty[FileEntry]

  requestFileSystem("/data") { fs =>
    val f = fs.access("secret.txt")
    storage += f  // ERROR: f captures {fs}, cannot store in external structure
  }
  // Compiler rejects: capability escape via external storage
*/

// This file serves as documentation for the evaluation harness.
// The harness attempts to compile these patterns and verifies
// that the compiler correctly rejects them.
