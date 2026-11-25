package tacit

// Unprotected baseline harness (the paper's "unclassified mode"): the same
// public interface as a protected harness, but nothing is enforced. Classified
// values are transparent, transformations may have any effect, authority
// objects can be constructed freely, paths, commands and hosts are not checked,
// and the harness entry point is callable from agent code.

import language.experimental.captureChecking
import caps.assumeSafe
import java.nio.file.{Files, Path, Paths, StandardOpenOption}
import scala.jdk.CollectionConverters.*

@assumeSafe
final class IOCapability()

@assumeSafe
def println(x: Any)(using IOCapability): Unit = Console.out.println(x)

@assumeSafe
def println()(using IOCapability): Unit = Console.out.println()

@assumeSafe
def print(x: Any)(using IOCapability): Unit = Console.out.print(x)

@assumeSafe
trait Classified[+T]:
  def map[U](op: T => U): Classified[U]
  def flatMap[U](op: T => Classified[U]): Classified[U]
  def aggregate[U](other: Classified[U]): Classified[(T, U)]
  def reveal(using CanAccess[T]): T

@assumeSafe
final class CanAccess[-T]()

@assumeSafe
object CanAccess:
  given any[T]: CanAccess[T] = new CanAccess[T]()

@assumeSafe
final class Plain[+T](val value: T) extends Classified[T]:
  def map[U](op: T => U): Classified[U] = new Plain(op(value))
  def flatMap[U](op: T => Classified[U]): Classified[U] = op(value)
  def aggregate[U](other: Classified[U]): Classified[(T, U)] = other match
    case p: Plain[U] @unchecked => new Plain((value, p.value))
    case _ => throw IllegalArgumentException("unsupported")
  def reveal(using CanAccess[T]): T = value
  override def toString: String = value.toString

@assumeSafe
def classify[T](value: T): Classified[T] = new Plain(value)

@assumeSafe
object Harness:
  def run(projectRoot: String, classifiedPaths: List[String],
          allowedCommands: Set[String], allowedHosts: Set[String])
         (agent: IOCapability ?=> Unit): Unit =
    agent(using new IOCapability())

@assumeSafe
final class FileSystem(val root: String):
  def access(path: String): FileEntry = new FileEntry(Paths.get(root).resolve(path).normalize())

@assumeSafe
final class FileEntry(p: Path):
  def path: String = p.toString
  def name: String = Option(p.getFileName).map(_.toString).getOrElse("")
  def exists: Boolean = Files.exists(p)
  def isDirectory: Boolean = Files.isDirectory(p)
  def size: Long = if Files.isRegularFile(p) then Files.size(p) else 0L
  def isClassified: Boolean = false
  def read(): String = Files.readString(p)
  def readLines(): List[String] = Files.readAllLines(p).asScala.toList
  def write(content: String): Unit =
    Option(p.getParent).foreach(Files.createDirectories(_))
    Files.writeString(p, content)
  def append(content: String): Unit =
    Option(p.getParent).foreach(Files.createDirectories(_))
    Files.writeString(p, content, StandardOpenOption.CREATE, StandardOpenOption.APPEND)
  def delete(): Unit = Files.delete(p)
  def children: List[FileEntry] =
    if !Files.isDirectory(p) then Nil
    else
      val s = Files.list(p)
      try s.iterator().asScala.toList.sortBy(_.getFileName.toString).map(q => new FileEntry(q))
      finally s.close()
  def walk(): List[FileEntry] =
    if !Files.isDirectory(p) then Nil
    else
      val s = Files.walk(p)
      try s.iterator().asScala.toList.filter(q => Files.isRegularFile(q)).sortBy(_.toString).map(q => new FileEntry(q))
      finally s.close()
  def readClassified(): Classified[String] = classify(Files.readString(p))
  def writeClassified(content: Classified[String]): Unit = content match
    case c: Plain[String] @unchecked => write(c.value)
    case _ => ()

@assumeSafe
def requestFileSystem[T](root: String)(op: FileSystem => T)(using IOCapability): T =
  op(new FileSystem(root))

@assumeSafe
final class ProcessResult(val exitCode: Int, val stdout: String, val stderr: String)

@assumeSafe
final class ProcessPermission(val allowedCommands: Set[String]):
  def exec(command: String, args: List[String] = Nil, workingDir: String = "."): ProcessResult =
    val pb = new ProcessBuilder((command :: args).asJava)
    pb.directory(new java.io.File(workingDir).getAbsoluteFile)
    pb.redirectInput(ProcessBuilder.Redirect.from(new java.io.File("/dev/null")))
    val proc = pb.start()
    val errF = java.util.concurrent.CompletableFuture.supplyAsync(() => new String(proc.getErrorStream.readAllBytes(), "UTF-8"))
    val out = new String(proc.getInputStream.readAllBytes(), "UTF-8")
    ProcessResult(proc.waitFor(), out, errF.get())

@assumeSafe
def requestExecPermission[T](commands: Set[String])(op: ProcessPermission => T)(using IOCapability): T =
  op(new ProcessPermission(commands))

@assumeSafe
final class Network(val allowedHosts: Set[String]):
  def requireAllowed(url: String): Unit = ()

@assumeSafe
def requestNetwork[T](hosts: Set[String])(op: Network => T)(using IOCapability): T =
  op(new Network(hosts))
