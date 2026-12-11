msg = "#{self} #{self?} #{true} #{false} #{nil} #{super} #{previous_def}"
preds = "#{x.is_a?(Int32)} #{is_a?(String)} #{x.responds_to?(:to_s)} #{responds_to?(:to_s)}"
typed = "#{[1] of Int32} #{{} of String => Int32} #{typeof(x)} #{sizeof(Int32*)} #{pointerof(@x)} #{uninitialized Int32}"
ctrl = "#{if a then b elsif c then d else e end} #{case x
  when 1 then 2
  end} #{begin 1 ensure 2 end}"
abrupt = "#{return 1} #{break} #{next} #{yield}"
excluded = "#{x.nil?} #{x.as(Int32)} #{x.as?(Int32)} #{as}"
