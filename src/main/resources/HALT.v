module HALT (
  input wire clock,      
  input wire[31:0] pc_i 
);
  reg [3:0] counter;
reg [31:0]  pc [2:0];
  always @(posedge clock) begin
 if (pc[2] == pc[1]) begin
      if (counter == 4'b1111) begin 
        dpic_halt(pc[1]);
        counter <= 4'b0000; 
      end else begin
        counter <= counter + 1;
      end
    end else begin
      counter <= 4'b0000; 
    end
    if(pc_i!=0)
    begin
    pc[0]<=pc_i;
    pc[1]<=pc[0];
    pc[2]<=pc[1];
    end
  end
endmodule
