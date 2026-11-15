package com.thesis._test;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.thesis._model.term.Term;
import com.thesis._util.TermPrinter;
import com.thesis._util.auUtils;
import com.thesis.alignment.*;
import com.thesis.antiunification.Ranked1;
import com.thesis.antiunification.Unranked1;
import com.thesis.clonedetection.ParserTree;
import com.github.javaparser.printer.YamlPrinter;

/***************************************************************
 * ANTIUNIFICATION MANUAL TESTS
 **************************************************************/

public class TestAntiunification {
  public static void main(String[] args) {
    test13();
  }

  private static void runAntiUnification(
    String code1,
    String code2
  ) {
    CallableDeclaration<?> method1 =
      StaticJavaParser.parseMethodDeclaration(code1);
    CallableDeclaration<?> method2 =
      StaticJavaParser.parseMethodDeclaration(code2);

    YamlPrinter printer = new YamlPrinter(false);

    System.out.println("METHOD 1:");
    System.out.println(printer.output(method1));

    int maxdepth = 100;
    Term term1 = ParserTree.parse(method1);
    TermPrinter.print(term1, maxdepth);

    Term term2 = ParserTree.parse(method2);
    TermPrinter.print(term2, maxdepth);

    Ranked1 ranked = new Ranked1();

    Unranked1 a1 = new Unranked1(new alLCSS());
    Unranked1 a2 = new Unranked1(new alSTM());

    // System.out.println("Ranked");
    // ranked.antiunify(term1, term2);

    System.out.println("LCSubstring");
    a1.antiunify(term1, term2, 1);
    auUtils.print2(a1.getSubst(), a1.getStore());

    System.out.println("STM");
    a2.antiunify(term1, term2, 1);
    auUtils.print2(a2.getSubst(), a2.getStore());

    // ranked.antiunify(term1, term2);
  }

/***************************************************************
 *	TESTCASES
 **************************************************************/

 private static void test13() {
   // THE ISSUE IS THE REUSE OF THE SIMPLENAME
   // RETURNVAL AND SETTER
   String code1 = """
   protected void UploadFile() {
         int returnVal = chooserSave.showOpenDialog(this);
         if (returnVal != JFileChooser.APPROVE_OPTION) {
             return;
         }
         if (FTPConnection.GetStatus() != 4) {
             FTPConnection.SetStatus(2);
         }
     }
   """;

   String code2 = """
   private void loadProperty(){
         final Method setter = propDescr.getWriteMethod();
         if (setter != null) {
             final Class parmType = setter.getParameterTypes()[0];
         }
     }
   """;

   runAntiUnification(code1, code2);
 }

  private static void test12() {
    // THE ISSUE IS THE REUSE OF THE SIMPLENAME
    // RETURNVAL AND SETTER
    String code1 = """
    protected void UploadFile() {
          int returnVal = chooserSave.showOpenDialog(this);
          if (returnVal != JFileChooser.APPROVE_OPTION) {
              return;
          }
          if (FTPConnection.GetStatus() == 4) {
              FTPConnection.SetStatus(2);
          }
      }
    """;

    String code2 = """
    private void loadProperty(){
          final Method setter = propDescr.getWriteMethod();
          if (setter != null) {
              final Class parmType = setter.getParameterTypes()[0];
          }
      }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test11() {
    String code1 = """
    public void test() {
        int i = 0;
        i += 1;
        f(i);
    }

    """;

    String code2 = """
    public void test() {
        int i = 0;
        i += 1;
        f(i);
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test10() {
    String code1 = """
    public void loadSourceCode() {
    	int length = MAX_SOURCE_LENGTH;
    	try {
    		File file = new File(filename);
    		length = (int) file.length();
    	} catch (SecurityException ex) {
    	}
    	char[] buff = new char[length];
    	InputStream is;
    	InputStreamReader isr;
    	CodeViewer cv = new CodeViewer();
    	URL url;
    	try {
    		url = getClass().getResource(filename);
    		is = url.openStream();
    		isr = new InputStreamReader(is);
    		BufferedReader reader = new BufferedReader(isr);
    		sourceCode = new String("<html><pre>");
    		String line = reader.readLine();
    		while (line != null) {
    			sourceCode += cv.syntaxHighlight(line) + " ";
    			line = reader.readLine();
    		}
    		sourceCode += "</pre></html>";
    	} catch (Exception ex) {
    		sourceCode = getString("SourceCode.error");
    	}
    }
    				""";

    String code2 = """
    void addDataFromURL(URL theurl) {
    	String line;
    	InputStream in = null;
    	try {
    		in = theurl.openStream();
    		BufferedReader data = new BufferedReader(new InputStreamReader(in));
    		while ((line = data.readLine()) != null) {
    			thetext.append(line + "\");
    		}
    	} catch (Exception e) {
    		System.out.println(e.toString());
    		thetext.append(theurl.toString());
    	}
    	try {
    		in.close();
    	} catch (Exception e) {
    	}
    }
    				""";

    runAntiUnification(code1, code2);
  }

  private static void test9() {
    String code1 = """
    private static void copyFile(final File from, final File to) throws IOException {
        final FileChannel in = new FileInputStream(from).getChannel();
        final FileChannel out = new FileOutputStream(to).getChannel();
        in.transferTo(0, in.size(), out);
    }
    """;

    String code2 = """
    private static void copyFile(File src, File dst) throws IOException {
        FileChannel in = new FileInputStream(src).getChannel();
        FileChannel out = new FileOutputStream(dst).getChannel();
        in.transferTo(0, in.size(), out);
        in.close();
        out.close();
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test8() {
    String code1 = """
        protected void copy(InputStream inputs, OutputStream outputs) throws IOException {
            IOUtils.copy(inputs, outputs);
        }

    """;

    String code2 = """
        protected void copy(Reader reader, OutputStream outputs) throws IOException {
            IOUtils.copy(reader, outputs);
        }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test7() {
    String code1 = """
    @Override
    protected FTPClient ftpConnect() throws SocketException, IOException, NoSuchAlgorithmException {
        FilePathItem fpi = getFilePathItem();
        FTPClient f = new FTPSClient();
        f.connect(fpi.getHost());
        f.login(fpi.getUsername(), fpi.getPassword());
        return f;
    }
    """;

    String code2 = """
    public void execute() {
        checkInput();
        try {
            client = new FTPClient();
            log("Connecting to " + ftpServer, Project.MSG_INFO);
            client.connect(ftpServer, ftpPort);
            checkFtpCode(client, "FTP server refused connection:");
            log("Connected", Project.MSG_INFO);
            log("Logging in", Project.MSG_INFO);
            if (!client.login(username, password)) {
                log("Login failed: " + client.getReplyString(), Project.MSG_ERR);
            }
            log("Login successful", Project.MSG_INFO);
            client.enterLocalPassiveMode();
            checkFtpCode(client, "Couldn't change connection type to passive: ");
            log("Changed to passive mode.", Project.MSG_VERBOSE);
            client.changeWorkingDirectory(remoteDir);
            checkFtpCode(client, "Can't change to directory: " + remoteDir);
            log("Listing FTP files", Project.MSG_INFO);
            for (int i = 0; i < remoteFileStrings.length; i++) {
                remoteFilePatterns = makePattern(remoteFileStrings[i]);
                numDir = remoteFilePatterns.length - 1;
                log("Setting number of directories to: " + numDir, Project.MSG_VERBOSE);
                FTPFile[] files = client.listFiles(remoteDir);
                files = followSymLink(client, files);
                log("# of files in " + remoteDir + " is " + files.length, Project.MSG_VERBOSE);
                scanDir(0, numDir, files, null);
            }
            bw.flush();
            bw.close();
        } catch (IOException ioe) {
            if (client.isConnected()) {
                try {
                    client.disconnect();
                } catch (IOException iof) {
                }
            }
            log("Could not connect to " + ftpServer + " " + ioe.getMessage(), Project.MSG_ERR);
        }
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test6() {
    String code1 = """
    public void x() {
        f(a);
        f(a);
        g(y);
    }
    """;

    String code2 = """
    public void x(){
        f(x);
        g(x);
        f(a);
        f(a);
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test5() {
    String code1 = """
    public void x() {
        f(a);
        f(b);
        x++;
    }
    """;

    String code2 = """
    public void x(){
        g(n);
        f(b);
        x++;
        x++;
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test4() {
    String code1 = """
    public void x() {
        f(a);
        f(b);
        f(c);
    }
    """;

    String code2 = """
    public void x(){
        f(a, a);
        f(b, b);
        f(c, c);
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test2() {
    String code1 = """
    public void mouseClicked(MouseEvent me) {
    if (Desktop.isDesktopSupported()) {
        Desktop desktop = Desktop.getDesktop();
    try {
        desktop.browse(new URI("URI1"));
    } catch (Exception e) {
        log.log(Level.WARNING, "MSG1: " + e.getMessage());
    } } }
    """;

    String code2 = """
    public static void openFileInDesktopApp(File file) throws IOException {
        Desktop desktop = Desktop.getDesktop();
    if(Desktop.isDesktopSupported()) {
        desktop.open(file); // is not opening an URI
    } else {
        throw new UnsupportedOperationException("MSG3");
    } }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test3() {
    String code1 = """
    public void add(int x, int y) {
        if(x) {
            x++;
        } else if (y) {
            x++;
        } else {
            x++;
        }
    }
    """;

    String code2 = """
    public void add(int b, int c) {
        if(x) {
            x++;
        } else if (y) {
            x++;
        } else {
            x++;
        }
    }
    """;

    runAntiUnification(code1, code2);
  }

  private static void test1() {
    String code1 = """
    public void add() {
        int x1 = x;
        int x2 = y;
        int x3 = z;
    }
    """;

    String code2 = """
    public void add() {
        int y1 = x;
        int y2 = y;
        int y3 = z;
    }
    """;

    runAntiUnification(code1, code2);
  }
}
