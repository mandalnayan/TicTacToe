package com.iispl.controller;


	import java.util.ArrayList;
	import java.util.List;
	import java.util.Map;
	import java.util.LinkedHashMap;

import org.zkoss.zk.ui.Executions;
	import org.zkoss.zk.ui.Sessions;
	import org.zkoss.zk.ui.event.Event;
	import org.zkoss.zk.ui.event.EventListener;
	import org.zkoss.zk.ui.event.EventQueue;
	import org.zkoss.zk.ui.event.EventQueues;
	import org.zkoss.zk.ui.select.SelectorComposer;
	import org.zkoss.zk.ui.select.annotation.Listen;
	import org.zkoss.zk.ui.select.annotation.Wire;
	import org.zkoss.zk.ui.util.Clients;
	import org.zkoss.zul.Button;
	import org.zkoss.zul.Div;
	import org.zkoss.zul.Label;
	import org.zkoss.zul.Messagebox;
	import org.zkoss.zul.Textbox;
	import org.zkoss.zul.Vbox;
	import org.zkoss.zul.Window;

	import com.iispl.service.GameService;

	public class Test_TicTacToeController extends SelectorComposer<Vbox> implements EventListener {

		@Wire
		private Button b1, b2, b3, b4, b5, b6, b7, b8, b9, resetGameBtn, pauseGameBtn, reloadGameBtn;

		@Wire
		Label turnMessage;

		@Wire
		Textbox tOTP;

		@Wire
		Div gameSpace;

		@Wire
		Div OtpSec;
		
		@Wire Label roomId;

		private static int subscriber = 0;
		private static final int TOTAL_SUBSCRIBER = 2;

		private static String playerTurn = "O";
		private String currentPlayer = "";
		private static boolean flag = true;
		List<Button> buttonList = null;
		static Map<String, List<String>> gameRooms = new LinkedHashMap<>();

		@Listen("onClick = #codeBtn")
		public void submitOtp() {
			String enteredOTP = tOTP.getText();
			String oldUser = "user" + gameRooms.size();
			String newUser = "user" + (gameRooms.size() + 1);
			if (gameRooms.isEmpty() || gameRooms.get(oldUser).size() == 2) {
				List<String> ls = new ArrayList<>();
				ls.add(enteredOTP);
				gameRooms.put(newUser, ls);
			} else {
				 String orginalOTP = gameRooms.get(oldUser).get(0);
				 if (!orginalOTP.equals(enteredOTP)) {
						Messagebox.show("Invalid game room id..!");
						return;
				 } else {
					 gameRooms.get(oldUser).add(enteredOTP);
					 newUser = oldUser;
				 }
			}
			gameSpace.setVisible(true);
			OtpSec.setVisible(false);
			roomId.setValue(newUser);   
			//alert("Your room key: " + newUser);
			Sessions.getCurrent().setAttribute("user", newUser);
		}

		@Listen("onClick = #resetCode")    
		public void resetUser() {
			subscriber = 0;
			tOTP.setValue("");
			Executions.sendRedirect("index.zul");
			String user = Sessions.getCurrent().getAttribute("user").toString();
			gameRooms.remove(user);
			alert(user = " has removed");
		}

//		Publish
		@Listen("onClick = .btn")   
		public void markButton(Event e) {
			Button clickedBtn = (Button) e.getTarget();
			buttonList = new ArrayList<>(List.of(b1, b2, b3, b4, b5, b6, b7, b8, b9));

			EventQueue<Event> EQ = EventQueues.lookup("gameServer", EventQueues.APPLICATION, true);

			String nextTurn = (flag ? "O" : "X");
			String payload = clickedBtn.getId() + ":" + currentPlayer + ":" + nextTurn + ":" + Sessions.getCurrent().getAttribute("user").toString();
			Event event = new Event("markBtn", null, payload);
			EQ.publish(event);
			//alert("current: " + currentPlayer + " : next " + nextTurn);
		}

		// Subscriber
		@Override
		public void doAfterCompose(Vbox comp) throws Exception {
			super.doAfterCompose(comp);
			buttonList = new ArrayList<>(List.of(b1, b2, b3, b4, b5, b6, b7, b8, b9));
			currentPlayer = flag ? "O" : "X";
		//	alert(currentPlayer);
			flag = !flag;
			EventQueue<Event> EQ = EventQueues.lookup("gameServer", EventQueues.APPLICATION, true);
			EQ.subscribe(this);
		}

		// Subscriber
		@Override
		public void onEvent(Event e) throws Exception {
			// Button is reset
			if (e.getName().equals("gameReset")) {
				gameRooms.clear();
				resetAllButton();
				return;				
			}
			
			String data[] = e.getData().toString().split(":");
			String clickedBtnId = data[0];
			// Base case
		
			String nextTurn = data[1], currentPlayer = data[2], currentSession = data[3];
			if (!currentSession.equals(Sessions.getCurrent().getAttribute("user"))) {
				alert("Other room playing..");
				return;
			} else {
				alert("Current Sesssion: " + currentSession + "\n" + "session: " + Sessions.getCurrent().getAttribute("user"));
			}
			Button clickedBtn = null;
			for (Button btn : buttonList) {
				if (btn.getId().equals(clickedBtnId)) {
					clickedBtn = btn;
					break;
				}
			}
			if (clickedBtn != null) {
				//currentPlayer = (String)Sessions.getCurrent().getAttribute("currentPlayer");
				if (!currentPlayer.equals(playerTurn)) {
					Clients.showNotification("Wait for your turn!");
					return;
				} else {
					markButton(clickedBtn, playerTurn);  			
					String res = GameService.checkWinner(buttonList);
					if (res != null) {
						alert(res);
					}
					playerTurn = nextTurn;
					flag = !flag;
				}
			}
		}

		/**
		 * Restart the game
		 */
		@Listen("onClick = #resetGameBtn")
		public void restartGame(Event e) {
			String btnId = e.getTarget().getId();
			playerTurn = "";
			alert("Game is resecting..!");
			EventQueue<Event> EQ = EventQueues.lookup("gameServer", EventQueues.APPLICATION, true);
			Event newEvent = new Event("gameReset", null, btnId);
			EQ.publish(newEvent);

			// GameService.resetAllButton();
			// Executions.sendRedirect("tictactoe.zul");
			Clients.showNotification("Game is resecting..!", true);
		}
		

		/**
		 * Mark the button
		 * 
		 * @param value
		 */
		private void markButton(Button btn, String value) {
			btn.setLabel(value);
			// Made the button disabled
			btn.setDisabled(true);
			// Made reset button visible once game start
			resetGameBtn.setVisible(true);

			// Made resume button in-visible once game start
			reloadGameBtn.setVisible(false);
			// Made pause button visible once game start
			pauseGameBtn.setVisible(true);
			if (value.equals("X")) {
				turnMessage.setValue("Tom's Turn");
				btn.setStyle("background-color: #aaefff; font-size: 30px;");
			} else {
				btn.setStyle("background-color: #9eec9b; font-size: 30px;");
				turnMessage.setValue("Gerry's Turn");
			}
		}

		public void resetAllButton() {
			buttonList = new ArrayList<>(List.of(b1, b2, b3, b4, b5, b6, b7, b8, b9));
			buttonList.forEach(btn -> {
				btn.setLabel("");
				btn.setDisabled(false);
				btn.setStyle("background-color: #d71212");
			});

		}
	}
