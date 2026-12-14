macro included
  def uid : Int64
    Int64.new(begin
      if true
        1
      else
        2
      end
    end)
  end
end

class Tx
  @@commit_callbacks = Hash(DB::Connection, Array(DB::Connection ->)).new { [] of DB::Connection -> }
  @@factories = Array(-> Int32).new
end
