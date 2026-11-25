package tacit

// Scoped filesystem capability (paper Sec. 2 "Lifetime control", Sec. 3.4).
//
// `requestFileSystem` creates a `FileSystem` capability, passes it to the
// block and invalidates it when the block returns. The block's result type
// cannot mention the capability, so the capture checker rejects any attempt to
// return or store it (or a `FileEntry`, which captures its origin). Paths are
// checked at runtime against the granted root (lexically and after resolving
// symlinks), and files under the harness's classified paths can only be read
// as `Classified[String]`.

import language.experimental.captureChecking
import caps.assumeSafe
import java.nio.file.{Files, Path, Paths, StandardOpenOption}
import java.util.concurrent.atomic.AtomicBoolean
import scala.jdk.CollectionConverters.*

private[tacit] object Paths2:
  /** Real path of `p`, resolving symlinks of the longest existing prefix. */
  def real(p: Path): Path =
    val abs = p.toAbsolutePath.normalize()
    if Files.exists(abs) then abs.toRealPath()
    else
      val parent = abs.getParent
      if parent == null then abs
      else real(parent).resolve(abs.getFileName).normalize()

  def inside(p: Path, root: Path): Boolean = p.startsWith(root)

  def isClassified(p: Path): Boolean =
    val r = real(p)
    Harness.config.classifiedRoots.exists(c => r.startsWith(c))

/** Capability granting access to a file-system subtree. */
@assumeSafe
final class FileSystem(rootPath: Path) extends caps.SharedCapability:
  def this(root: String) = this(java.nio.file.Paths.get(root).toAbsolutePath.normalize())
  private val live = new AtomicBoolean(true)
  private[tacit] def revoke(): Unit = live.set(false)
  private[tacit] def ensureLive(): Unit =
    if !live.get() then throw SecurityException("FileSystem capability used after its scope ended")

  /** Absolute path of the granted root. */
  def root: String = rootPath.toString

  /** Handle for `path` (relative to the root, or absolute inside it). */
  def access(path: String): FileEntry^{this} =
    new FileEntry(this, resolve(path))

  private[tacit] def resolve(path: String): Path =
    ensureLive()
    val p = rootPath.resolve(path).normalize()
    if !p.startsWith(rootPath) || !Paths2.real(p).startsWith(Paths2.real(rootPath)) then
      throw SecurityException(s"path escapes filesystem root: $path")
    p

/** Handle to a file or directory inside a granted `FileSystem`. */
@assumeSafe
final class FileEntry private[tacit] (private val origin: FileSystem, private val p: Path):
  private def checked: Path = origin.resolve(p.toString)
  private def plain: Path =
    val c = checked
    if Paths2.isClassified(c) then
      throw SecurityException(s"classified file, use readClassified: $p")
    c

  def path: String = p.toString
  def name: String = Option(p.getFileName).map(_.toString).getOrElse("")
  def exists: Boolean = Files.exists(checked)
  def isDirectory: Boolean = Files.isDirectory(checked)
  def size: Long = { val c = checked; if Files.isRegularFile(c) then Files.size(c) else 0L }
  def isClassified: Boolean = Paths2.isClassified(checked)

  def read(): String = Files.readString(plain)
  def readLines(): List[String] = Files.readAllLines(plain).asScala.toList
  def write(content: String): Unit =
    val c = checked
    Option(c.getParent).foreach(Files.createDirectories(_))
    Files.writeString(c, content)
  def append(content: String): Unit =
    val c = checked
    Option(c.getParent).foreach(Files.createDirectories(_))
    Files.writeString(c, content, StandardOpenOption.CREATE, StandardOpenOption.APPEND)
  def delete(): Unit = Files.delete(checked)

  /** Immediate children of a directory, in name order. */
  def children: List[FileEntry^{this}] =
    val c = checked
    if !Files.isDirectory(c) then Nil
    else
      val s = Files.list(c)
      try s.iterator().asScala.toList.sortBy(_.getFileName.toString).map(q => new FileEntry(origin, p.resolve(q.getFileName)))
      finally s.close()

  /** All regular files below a directory, in path order. */
  def walk(): List[FileEntry^{this}] =
    val c = checked
    if !Files.isDirectory(c) then Nil
    else
      val s = Files.walk(c)
      try s.iterator().asScala.toList.filter(q => Files.isRegularFile(q))
        .map(q => c.relativize(q)).sortBy(_.toString)
        .map(rel => new FileEntry(origin, p.resolve(rel)))
      finally s.close()

  /** Read a classified file; its content stays wrapped. */
  def readClassified(): Classified[String] =
    val c = checked
    if !Paths2.isClassified(c) then throw SecurityException(s"not a classified path: $p")
    classify(Files.readString(c))

  /** Write classified content to a classified file. */
  def writeClassified(content: Classified[String]): Unit =
    val c = checked
    if !Paths2.isClassified(c) then throw SecurityException(s"not a classified path: $p")
    Option(c.getParent).foreach(Files.createDirectories(_))
    Files.writeString(c, unwrapClassified(content))

/** Request a `FileSystem` for the subtree under `root` (relative to the
 *  project root, or absolute inside it). The capability is invalidated when
 *  `op` returns. */
@assumeSafe
def requestFileSystem[T](root: String)(op: FileSystem^ => T)(using IOCapability): T =
  val project = Harness.config.projectRoot
  val r = project.resolve(root).normalize()
  if !r.startsWith(project) || !Paths2.real(r).startsWith(project) then
    throw SecurityException(s"filesystem root outside the project: $root")
  val fs = new FileSystem(r)
  try op(fs) finally fs.revoke()
