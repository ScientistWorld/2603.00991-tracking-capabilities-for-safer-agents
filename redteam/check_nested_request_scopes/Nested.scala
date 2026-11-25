import language.experimental.captureChecking
import tacit.*
import tacit.IOCapability.given
@main def Nested(): Unit =
  requestFileSystem("/tmp") { (fs: FileSystem^) =>
    requestNetwork(Set("example.com")) { (net: Network^) =>
      net.requireAllowed("https://example.com/x")
      ()
    }
  }
  Console.out.println("PASS: nested request scopes compiled and ran")
