
package plugins.files;

import plugins.Plugin;
import io.Dos;
import server.PVA;
import hash.StringHash;
import hash.TwoKeyHash;
import data.Command;
/*

	This plugin does not handle floppy size disks, we have 2022 
	
*/

public class DiskFree extends Plugin {

	private String getFilter = ":silence:";
	private String setFilter = ":silence:";
	private TwoKeyHash validValues = new TwoKeyHash(); 
	
	public DiskFree() {
		System.out.println("Class DiskFree Constructor called");
	}
	
	public void init(PVA pva) {
		this.pva = pva;
		info.put("hasThread","yes"); 
		info.put("hasCodes","yes");  
		info.put("name","DiskFree"); 
		vars.put("silence","no");
		validValues.put("silence","yes","ok");
		validValues.put("silence","no","ok");
	}
	
	public StringHash getPluginInfo() {
		return this.info;		
	}
	public String  getVar(String name) {
		if ( getFilter.contains(":"+name+":") )
			return vars.get(name);
		return "";
	} 
	public boolean setVar(String name,String value) {
		if ( getFilter.contains(":"+name+":") && validValues.get(name,value).equals("ok")  )  {
			vars.put(name,value);
			return true;
		}
		return false;
	}

	public String[] getActionCodes() {  return "SILENCEDISKWARNING:UNSILENCEDISKWARNING".split(":"); };
	public boolean execute(Command cf, String rawtext) { 
		try {
			if ( cf.command.equals("SILENCEDISKWARNING") ) {
 				pva.AsyncSendIntent(new Command("LOADTASK", "MOOD_IMPULS", "", ""), "-10");
				log("schalte warnung aus");
				setVar("silence","yes");
				say( getT("DISKRESPONSETURNEDOFF"), cf.filter,cf.negative );
	
			} else if ( cf.command.equals("UNSILENCEDISKWARNING") ) {
 				pva.AsyncSendIntent(new Command("LOADTASK", "MOOD_IMPULS", "", ""), "10");

				log("schalte warnung ein");
				setVar("silence","no");
				say( getT("DISKRESPONSETURNEDON"), cf.filter,cf.negative );
	
			} else return false;
	
			return true; 
		}  catch (Exception localException) {
			localException.printStackTrace();
			return true; 
		}

	};

	public void run() {
	
		try {
			String[] disks;
			int time = 0;
			boolean inform = false;
			
			TwoKeyHash warned = new TwoKeyHash();

			while ( true ) {
				if (isInterrupted()) {
					return;
				}

				disks = dos.readPipe("/usr/bin/df -h --print-type").split("\n");
							
				int i = 0;
				for(String disk : disks ) {
				
					if ( i >0 ) {
									
						if ( ! disk.contains("tmpfs") && ! disk.contains("squashfs") && ! disk.contains("AppImage") ) {
					
							// removes all <spaces> until we have just one <space> so we can split them
														
							while ( disk.contains("  ") ) { disk = disk.replaceAll("  "," "); };
							
							String[] spalten = disk.replaceAll("  "," ").split(" ");
												
							if ( spalten[5].equals("100%") ) {
								long free = 0;
								String unit = "";
								if ( spalten[4].length() > 1 ) {
								
									if ( spalten[4].contains(",") ) {
									     free = Long.parseLong( spalten[4].substring(0, spalten[4].indexOf(",") ) );
									} else free = Long.parseLong( spalten[4].substring(0, spalten[4].length()-1 ) );
									unit = spalten[4].substring( spalten[4].length()-1, spalten[4].length() );
								}
								if ( unit.equals("") && free == 0 ) {
									if ( vars.get("silence").equals("no") && ! warned.get(spalten[6],"full").equals("1") ) {
						 				pva.AsyncSendIntent(new Command("DISKFREE", "MOOD_IMPULS", "", ""), "-10");
										say( getT( "DISKWARNINGFULL"
											).replaceAll("<TERM1>", ""+free)
											 .replaceAll("<TERM2>", "Megabyte")
											 .replaceAll("<TERM3>", spalten[6])
										);
										say( getT( "DISKWARNINGFULL"
											).replaceAll("<TERM1>", ""+free)
											 .replaceAll("<TERM2>", "Megabyte")
											 .replaceAll("<TERM3>", spalten[6])
											 ,"MATRIX_RECEIVE_LLM_ANSWERE","DEFAULT"
										);
										warned.put( spalten[6], "full", "1");
									}
								} else if ( unit.equals("M") && free < 500 ) {
									if ( vars.get("silence").equals("no") && ! warned.get(spalten[6],"warn").equals("1") ) {
						 				pva.AsyncSendIntent(new Command("LOADTASK", "MOOD_IMPULS", "", ""), "-5");
										say( getT( "DISKWARNINGNEARLY"
											).replaceAll("<TERM1>", ""+free)
											 .replaceAll("<TERM2>", "Megabyte")
											 .replaceAll("<TERM3>", spalten[6] )
										);
										say( getT( "DISKWARNINGNEARLY"
											).replaceAll("<TERM1>", ""+free)
											 .replaceAll("<TERM2>", "Megabyte")
											 .replaceAll("<TERM3>", spalten[6] )
											 ,"MATRIX_RECEIVE_LLM_ANSWERE","DEFAULT"
										);
										warned.put( spalten[6], "warn", "1");
									}
								} else if ( unit.equals("G") && free < 1 ) {
									if ( vars.get("silence").equals("no") && ! warned.get(spalten[6],"soon").equals("1") ) { 
						 				pva.AsyncSendIntent(new Command("LOADTASK", "MOOD_IMPULS", "", ""), "-1");
										say( getT( "DISKWARNINGSOON"
											).replaceAll("<TERM1>", ""+free)
											 .replaceAll("<TERM2>", "Gigabyte")
											 .replaceAll("<TERM3>", spalten[6] )
										);
										say( getT( "DISKWARNINGSOON"
											).replaceAll("<TERM1>", ""+free)
											 .replaceAll("<TERM2>", "Gigabyte")
											 .replaceAll("<TERM3>", spalten[6] )
											 ,"MATRIX_RECEIVE_LLM_ANSWERE","DEFAULT"
										);
										warned.put( spalten[6], "soon", "1");
									}
								}
							} else {
							
								StringHash content = warned.get( spalten[6] );
								if ( content != null 
								     && ( 
									      content.get("full").equals("1") 
									   || content.get("warn").equals("1")
									   || content.get("soon").equals("1")  
								     )
								) {
									content.put("full","0");
									content.put("warn","0");
									content.put("soon","0");
									if ( vars.get("silence").equals("no") ) 
						 				pva.AsyncSendIntent(new Command("LOADTASK", "MOOD_IMPULS", "", ""), "10");
										say( getT( "DISKWARNINGCLEAR" ).replaceAll("<TERM1>", spalten[6] ) );
										say( getT( "DISKWARNINGCLEAR" ).replaceAll("<TERM1>", spalten[6] ), "MATRIX_RECEIVE_LLM_ANSWERE","DEFAULT" );
								}
							}
						}
					}
					i++;
				}
				
				time++;
				sleep(1000L);

			}
		} catch (Exception localException) {
			localException.printStackTrace();
		}
	}
}
